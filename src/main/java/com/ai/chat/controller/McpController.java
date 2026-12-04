package com.ai.chat.controller;

import com.ai.chat.model.LlmRequest;
import com.ai.chat.model.LlmResponse;
import com.ai.chat.service.AiChatServiceFactory;
import com.ai.chat.tool.ToolCallOrchestrator;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/mcp")
public class McpController {
    private final AiChatServiceFactory modelFactory;
    private final ToolCallOrchestrator orchestrator;

    public McpController(AiChatServiceFactory modelFactory, ToolCallOrchestrator orchestrator) {
        this.modelFactory = modelFactory;
        this.orchestrator = orchestrator;
    }

    public record JobQueryRequest(String q, String message) {}

    @PostMapping("/job")
    public LlmResponse search(@RequestBody JobQueryRequest request,
                              @RequestParam(required = false) String provider) {
        String query = request.q() != null && !request.q().isBlank()
                ? request.q() : request.message();
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("q or message must be provided");
        }
        return orchestrator.execute(modelFactory.get(provider), LlmRequest.user(query));
    }
}
