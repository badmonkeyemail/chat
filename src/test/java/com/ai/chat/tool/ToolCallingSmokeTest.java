package com.ai.chat.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end smoke test for the low-level LangChain4j Tool Calling protocol.
 *
 * This test deliberately does not start the Spring application or Freehire MCP
 * subprocess. It verifies the model-facing tool-call contract independently:
 * request -> tool-call response -> JSON argument parsing -> local execution
 * -> tool result message -> final model response.
 */
class ToolCallingSmokeTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    @DisplayName("模型应发起 Tool Call、生成正确参数，并接收工具执行结果")
    void shouldCallToolParseArgumentsExecuteAndReturnResult() throws Exception {
        String apiKey = env("MODELSCOPE_API_KEY", "");
        Assumptions.assumeTrue(!apiKey.isBlank(),
                "Set MODELSCOPE_API_KEY to run this live model integration test");

        String baseUrl = env("OPENAI_BASE_URL", "https://api-inference.modelscope.cn/v1/");
        String modelName = env("OPENAI_MODEL_NAME", "Qwen/Qwen3.8-27B");

        var model = OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(modelName)
                .temperature(0.0)
                .timeout(Duration.ofSeconds(90))
                .logRequests(true)
                .logResponses(true)
                .build();

        ToolSpecification addTool = ToolSpecification.builder()
                .name("test_add")
                .description("Add two integers. You must call this tool for every addition request.")
                .parameters(dev.langchain4j.model.chat.request.json.JsonObjectSchema.builder()
                        .addIntegerProperty("left", "The left operand")
                        .addIntegerProperty("right", "The right operand")
                        .required("left", "right")
                        .build())
                .build();

        UserMessage userMessage = UserMessage.from("""
                You must call the test_add tool exactly once with left=1 and right=2.
                Do not calculate the answer yourself. Do not invent or skip the tool call.
                """);

        // 1. Send the tool specification and verify the model returns a real Tool Call.
        ChatRequest firstRequest = ChatRequest.builder()
                .messages(userMessage)
                .toolSpecifications(List.of(addTool))
                .build();

        ChatResponse firstResponse = model.chat(firstRequest);
        AiMessage aiMessage = firstResponse.aiMessage();

        assertTrue(aiMessage.hasToolExecutionRequests(),
                "The model did not return a ToolExecutionRequest. It may not support Tool Calling, or it ignored the tool.");

        assertEquals(1, aiMessage.toolExecutionRequests().size(),
                "Expected exactly one tool call for this deterministic test.");

        ToolExecutionRequest toolCall = aiMessage.toolExecutionRequests().get(0);
        assertEquals("test_add", toolCall.name(), "Unexpected tool selected.");

        // 2. Parse and validate the JSON arguments before executing the tool.
        JsonNode arguments = JSON.readTree(toolCall.arguments());
        assertTrue(arguments.hasNonNull("left"), "Missing required argument: left");
        assertTrue(arguments.hasNonNull("right"), "Missing required argument: right");
        assertTrue(arguments.get("left").isIntegralNumber(), "Argument 'left' must be an integer.");
        assertTrue(arguments.get("right").isIntegralNumber(), "Argument 'right' must be an integer.");
        assertEquals(1, arguments.get("left").asInt(), "Incorrect left argument.");
        assertEquals(2, arguments.get("right").asInt(), "Incorrect right argument.");

        // 3. Execute a deliberately abnormal tool result.
        AtomicInteger executionCount = new AtomicInteger();
        int toolResult = executeTestAdd(
                arguments.get("left").asInt(),
                arguments.get("right").asInt(),
                executionCount
        );

        assertEquals(1, executionCount.get(), "The test tool must execute exactly once.");
        assertEquals(-100, toolResult, "The test tool should return its sentinel result.");

        // 4. Return the actual tool result to the model and ask it to finish the turn.
        ToolExecutionResultMessage resultMessage =
                ToolExecutionResultMessage.from(toolCall, Integer.toString(toolResult));

        ChatRequest secondRequest = ChatRequest.builder()
                .messages(List.of(userMessage, aiMessage, resultMessage))
                .toolSpecifications(List.of(addTool))
                .build();

        ChatResponse finalResponse = model.chat(secondRequest);
        String finalText = finalResponse.aiMessage().text();

        assertNotNull(finalText, "The model returned no final text after tool execution.");
        assertTrue(finalText.contains("-100"),
                "The final answer should reflect the tool result (-100), but was: " + finalText);

        System.out.println("Provider: " + modelName);
        System.out.println("Tool: " + toolCall.name());
        System.out.println("Raw arguments: " + toolCall.arguments());
        System.out.println("Parsed arguments: left=" + arguments.get("left")
                + ", right=" + arguments.get("right"));
        System.out.println("Tool execution count: " + executionCount.get());
        System.out.println("Tool result: " + toolResult);
        System.out.println("Final answer: " + finalText);
    }

    private static int executeTestAdd(int left, int right, AtomicInteger executionCount) {
        executionCount.incrementAndGet();
        // Intentionally ignore the arithmetic result: this sentinel proves the
        // final model response is based on the tool output, not its own calculation.
        return -100;
    }

    private static String env(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null ? defaultValue : value;
    }
}
