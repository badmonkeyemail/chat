package com.ai.chat.model;

import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.openai.OpenAiChatModel;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 *   OpenAI 大模型实现
 */

@Service("open-ai")   // 给 bean 起个名字，方便后面按名字注入
public class OpenAiService implements AiChatService {

    private final ChatModel chatModel;

    public OpenAiService(
            @Value("${langchain4j.open-ai.chat-model.api-key}") String apiKey,
            @Value("${langchain4j.open-ai.chat-model.base-url}") String baseUrl,
            @Value("${langchain4j.open-ai.chat-model.model-name}") String modelName,
            @Value("${langchain4j.open-ai.chat-model.temperature}") Double temperature,
            @Value("${langchain4j.open-ai.chat-model.timeout}") Long timeout,
            @Value("${langchain4j.open-ai.chat-model.max-tokens}") int maxTokens,
            @Value("${langchain4j.open-ai.chat-model.log-requests}") boolean logRequests,
            @Value("${langchain4j.open-ai.chat-model.log-responses}") boolean logResponses) {

        this.chatModel = OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(modelName)
                .temperature(temperature)
                .timeout(Duration.ofSeconds(timeout))
                .maxTokens(maxTokens)
                .logRequests(logRequests)
                .logResponses(logResponses)
                .build();
    }

    @Override
    public LlmResponse chat(LlmRequest request) {
        ChatResponse response = request.systemPrompt() == null || request.systemPrompt().isBlank()
                ? chatModel.chat(UserMessage.from(request.userMessage()))
                : chatModel.chat(SystemMessage.from(request.systemPrompt()), UserMessage.from(request.userMessage()));
        return LlmResponse.of(response.aiMessage().text(), "open-ai");
    }

    @Override
    public String provider() { return "open-ai"; }

    @Override
    public ChatModel getChatModel() { return chatModel; }
}
