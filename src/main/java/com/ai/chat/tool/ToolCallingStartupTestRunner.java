package com.ai.chat.tool;

import com.ai.chat.model.AiChatService;
import com.ai.chat.model.LlmRequest;
import com.ai.chat.model.LlmResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Opt-in startup integration test for the complete LangChain4j tool execution loop.
 *
 * Enable with AI_TOOLS_STARTUP_TEST_ENABLED=true. A failed test aborts application startup.
 */
@Component
@ConditionalOnProperty(prefix = "ai.tools.startup-test", name = "enabled", havingValue = "true")
public class ToolCallingStartupTestRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ToolCallingStartupTestRunner.class);

    private final List<AiChatService> services;
    private final ToolCallOrchestrator orchestrator;
    private final StartupToolCallingTestTool testTool;
    private final String provider;

    public ToolCallingStartupTestRunner(
            List<AiChatService> services,
            ToolCallOrchestrator orchestrator,
            StartupToolCallingTestTool testTool,
            @Value("${ai.tools.startup-test.provider:${ai.provider:open-ai}}") String provider) {
        this.services = services;
        this.orchestrator = orchestrator;
        this.testTool = testTool;
        this.provider = provider;
    }

    @Override
    public void run(ApplicationArguments args) {
        AiChatService service = services.stream()
                .filter(candidate -> candidate.provider().equalsIgnoreCase(provider))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Tool Calling startup test cannot find provider: " + provider));

        testTool.reset();
        String prompt = """
                This is an automated tool-calling integration test.
                Call the captureSearchCriteria tool exactly once with these exact arguments:
                keyword = Java
                location = Singapore
                page = 2
                Do not invent or change any argument. Do not answer without calling the tool.
                After the tool returns, include its exact result marker in your final answer.
                """;

        log.info("Starting Tool Calling self-test. provider={}", service.provider());
        LlmResponse response = orchestrator.execute(service, LlmRequest.user(prompt));

        StartupToolCallingTestTool.ObservedArguments actual = testTool.observedArguments();
        if (testTool.invocationCount() != 1) {
            throw new IllegalStateException("Tool Calling self-test failed: expected exactly one tool invocation, actual="
                    + testTool.invocationCount());
        }
        if (actual == null
                || !"Java".equals(actual.keyword())
                || !"Singapore".equalsIgnoreCase(actual.location())
                || actual.page() != 2) {
            throw new IllegalStateException("Tool Calling self-test failed: incorrect tool arguments. actual=" + actual);
        }
        if (response.content() == null
                || !response.content().contains(StartupToolCallingTestTool.resultMarker())) {
            throw new IllegalStateException("Tool Calling self-test failed: final model response did not echo the tool result marker. response="
                    + response.content());
        }

        log.info("Tool Calling self-test PASSED. provider={}, invocationCount={}, parsedArguments={}, finalResponse={}",
                service.provider(), testTool.invocationCount(), actual, response.content());
    }
}
