package com.ai.chat.tool;

import com.ai.chat.model.AiChatService;
import com.ai.chat.model.LlmRequest;
import com.ai.chat.model.LlmResponse;
import dev.langchain4j.mcp.McpToolProvider;
import dev.langchain4j.service.AiServices;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Delegates the protocol-level model -> tool -> tool-result -> model loop to LangChain4j AiServices.
 * Java tools and MCP tools are supplied through their respective LangChain4j integration points.
 */
@Service
public class ToolCallOrchestrator {
    private interface ToolEnabledAssistant {
        String chat(String message);
    }

    private final ToolRegistry registry;
    private final McpToolProvider mcpToolProvider;
    private final int maxSequentialCalls;
    private final ConcurrentHashMap<String, ToolEnabledAssistant> assistants = new ConcurrentHashMap<>();

    public ToolCallOrchestrator(
            ToolRegistry registry,
            McpToolProvider mcpToolProvider,
            @Value("${ai.tools.max-sequential-calls:8}") int maxSequentialCalls) {
        this.registry = registry;
        this.mcpToolProvider = mcpToolProvider;
        this.maxSequentialCalls = Math.max(1, maxSequentialCalls);
    }

    public LlmResponse execute(AiChatService service, LlmRequest request) {
        ToolEnabledAssistant assistant = assistants.computeIfAbsent(
                service.provider(), ignored -> buildAssistant(service));
        String prompt = request.systemPrompt() == null || request.systemPrompt().isBlank()
                ? request.userMessage()
                : "[System instructions]\n" + request.systemPrompt()
                    + "\n\n[User request]\n" + request.userMessage();
        return LlmResponse.of(assistant.chat(prompt), service.provider());
    }

    private ToolEnabledAssistant buildAssistant(AiChatService service) {
        AiServices<ToolEnabledAssistant> builder = AiServices.builder(ToolEnabledAssistant.class)
                .chatModel(service.getChatModel())
                .maxSequentialToolsInvocations(maxSequentialCalls)
                .toolProvider(mcpToolProvider);
        if (!registry.tools().isEmpty()) {
            builder.tools(registry.tools().toArray());
        }
        return builder.build();
    }
}
