package com.ai.chat.model;

import com.google.genai.Client;
import com.google.genai.types.ClientOptions;
import com.google.genai.types.ProxyOptions;
import com.google.genai.types.ProxyType;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.google.genai.GoogleGenAiChatModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service("gemini")
public class GeminiService implements AiChatService {

    private final ChatModel chatModel;

    public GeminiService(
            @Value("${langchain4j.gemini.api-key}") String apiKey,
            @Value("${langchain4j.gemini.model-name}") String modelName,
            @Value("${langchain4j.gemini.temperature}") Double temperature,
            @Value("${langchain4j.gemini.max-output-tokens}") int maxOutputTokens,
            @Value("${langchain4j.gemini.timeout}") Long timeout,
            @Value("${langchain4j.gemini.log-requests}") boolean logRequests,
            @Value("${langchain4j.gemini.log-responses}") boolean logResponses,
            @Value("${langchain4j.gemini.proxy.enabled}") boolean proxyEnabled,
            @Value("${langchain4j.gemini.proxy.type}") String proxyType,
            @Value("${langchain4j.gemini.proxy.host}") String proxyHost,
            @Value("${langchain4j.gemini.proxy.port}") int proxyPort) {

        // 在 GeminiService 构造器中按需构建 ClientOptions：
        ClientOptions.Builder clientOptionsBuilder = ClientOptions.builder();
        if (proxyEnabled) {
            ProxyOptions proxyOptions = ProxyOptions.builder()
                    .type("SOCKS".equalsIgnoreCase(proxyType) ? ProxyType.Known.SOCKS : ProxyType.Known.HTTP)
                    .host(proxyHost)
                    .port(proxyPort)
                    .build();
            clientOptionsBuilder.proxyOptions(proxyOptions);
        }

        Client.Builder clientBuilder = Client.builder()
                .clientOptions(clientOptionsBuilder.build());

        if (apiKey != null && !apiKey.isBlank()) {
            clientBuilder.apiKey(apiKey);
        }

        this.chatModel = GoogleGenAiChatModel.builder()
                .client(clientBuilder.build())
                //.apiKey(apiKey)
                .modelName(modelName)
                .temperature(temperature)
                .maxOutputTokens(maxOutputTokens)
                .timeout(Duration.ofSeconds(timeout))
                .logRequests(logRequests)
                .logResponses(logResponses)
                .maxRetries(0)
                .build();
    }

    @Override
    public LlmResponse chat(LlmRequest request) {
        ChatResponse response = request.systemPrompt() == null || request.systemPrompt().isBlank()
                ? chatModel.chat(UserMessage.from(request.userMessage()))
                : chatModel.chat(SystemMessage.from(request.systemPrompt()), UserMessage.from(request.userMessage()));
        return LlmResponse.of(response.aiMessage().text(), "gemini");
    }

    @Override
    public String provider() { return "gemini"; }

    @Override
    public ChatModel getChatModel() { return chatModel; }
}