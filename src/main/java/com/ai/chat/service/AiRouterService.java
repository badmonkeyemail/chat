package com.ai.chat.service;

import com.ai.chat.model.AiChatService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class AiRouterService {

    private final Map<String, AiChatService> services;
    private final String defaultProvider;

    public AiRouterService(
            Map<String, AiChatService> services,
            @Value("${ai.provider:open-ai}") String defaultProvider) {
        this.services = services;
        this.defaultProvider = defaultProvider;
    }

    public AiChatService getService(String provider) {
        String key = (provider == null || provider.isBlank()) ? defaultProvider : provider;
        AiChatService target = services.get(key);
        if (target == null) {
            throw new IllegalArgumentException("不支持的模型提供方: " + key);
        }
        return target;
    }

    public String chat(String provider, String message) {
        return getService(provider).chat(message);
    }
}
