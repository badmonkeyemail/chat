package com.ai.chat.controller;

import com.ai.chat.model.LlmRequest;
import com.ai.chat.model.LlmResponse;
import com.ai.chat.service.AiChatServiceFactory;
import com.ai.chat.tool.ToolCallOrchestrator;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/ai")
public class ChatController {
    private final AiChatServiceFactory factory;
    private final ToolCallOrchestrator orchestrator;

    public ChatController(AiChatServiceFactory factory, ToolCallOrchestrator orchestrator) {
        this.factory = factory;
        this.orchestrator = orchestrator;
    }

    public record ChatRequest(String provider, String systemPrompt, String message, boolean enableTools) {}

    @PostMapping("/chat")
    public LlmResponse chat(@RequestBody ChatRequest request) {
        LlmRequest llmRequest = new LlmRequest(request.systemPrompt(), request.message());
        var service = factory.get(request.provider());
        return request.enableTools()
                ? orchestrator.execute(service, llmRequest)
                : service.chat(llmRequest);
    }
}
