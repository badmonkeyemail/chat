package com.ai.chat.model;

import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.ollama.OllamaChatModel;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 *   Ollama 大模型实现
 */
@Service("ollama")     // 给 bean 起个名字，方便后面按名字注入
public class OllamaService implements AiChatService {

    private final ChatModel chatModel;

    public OllamaService(
            @Value("${langchain4j.ollama.base-url}") String baseUrl,
            @Value("${langchain4j.ollama.model-name}") String modelName,
            @Value("${langchain4j.ollama.temperature}") Double temperature,
            @Value("${langchain4j.ollama.timeout}") Long timeout,
            @Value("${langchain4j.ollama.log-requests}") boolean logRequests,
            @Value("${langchain4j.ollama.log-responses}") boolean logResponses) {

        this.chatModel = OllamaChatModel.builder()
                .baseUrl(baseUrl)
                .modelName(modelName)
                .temperature(temperature)
                .timeout(Duration.ofSeconds(timeout))
                .logRequests(logRequests)
                .logResponses(logResponses)
                .build();
    }

    @Override
    public String chat(String userMessage) {
        return chatModel.chat(userMessage);
    }

    @Override
    public String chatWithSystem(String systemPrompt, String userMessage) {
        ChatResponse response = chatModel.chat(
                SystemMessage.from(systemPrompt),
                UserMessage.from(userMessage)
        );
        return response.aiMessage().text();
    }

    @Override
    public ChatModel getChatModel() {
        return chatModel;
    }

}
