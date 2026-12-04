package com.ai.chat.service;

import com.ai.chat.model.AiChatService;
import com.ai.chat.model.LlmRequest;
import com.ai.chat.model.LlmResponse;
import org.springframework.stereotype.Service;

/** Compatibility facade; provider lookup is centralized in AiChatServiceFactory. */
@Service
public class AiRouterService {
    private final AiChatServiceFactory factory;

    public AiRouterService(AiChatServiceFactory factory) { this.factory = factory; }

    public AiChatService getService(String provider) { return factory.get(provider); }

    public LlmResponse chat(String provider, LlmRequest request) {
        return factory.get(provider).chat(request);
    }
}
