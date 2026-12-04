package com.ai.chat.service;

import com.ai.chat.model.AiChatService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;

/** Central registry and default-provider resolver for all LLM adapters. */
@Service
public class AiChatServiceFactory {
    private final Map<String, AiChatService> services;
    private final String defaultProvider;

    public AiChatServiceFactory(
            Map<String, AiChatService> services,
            @Value("${ai.provider:open-ai}") String defaultProvider) {
        this.services = Map.copyOf(services);
        this.defaultProvider = defaultProvider;
    }

    public AiChatService get() { return get(null); }

    public AiChatService get(String provider) {
        String key = provider == null || provider.isBlank() ? defaultProvider : provider;
        AiChatService service = services.get(key);
        if (service == null) {
            throw new IllegalArgumentException("Unsupported provider: " + key
                    + "; available providers: " + services.keySet());
        }
        return service;
    }

    public Map<String, AiChatService> available() { return services; }
}
