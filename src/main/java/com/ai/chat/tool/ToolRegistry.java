package com.ai.chat.tool;

import dev.langchain4j.mcp.McpToolProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unified tool access point: Java @Tool beans are registered here and MCP tools
 * are exposed through LangChain4j's McpToolProvider.
 */
@Component
public class ToolRegistry {
    private final Map<String, Object> javaTools = new ConcurrentHashMap<>();
    private final ObjectProvider<McpToolProvider> mcpToolProvider;

    public ToolRegistry(List<JavaTool> discoveredTools, ObjectProvider<McpToolProvider> mcpToolProvider) {
        this.mcpToolProvider = mcpToolProvider;
        if (discoveredTools != null) {
            discoveredTools.forEach(tool -> register(tool.toolGroup(), tool.toolObject()));
        }
    }

    public void register(String name, Object tool) {
        if (name == null || name.isBlank() || tool == null) {
            throw new IllegalArgumentException("Tool name and instance are required");
        }
        Object previous = javaTools.putIfAbsent(name, tool);
        if (previous != null && previous != tool) {
            throw new IllegalStateException("Duplicate Java tool group: " + name);
        }
    }

    public Collection<Object> javaTools() { return List.copyOf(javaTools.values()); }
    public List<String> javaToolNames() { return List.copyOf(javaTools.keySet()); }
    public McpToolProvider mcpTools() { return mcpToolProvider.getIfAvailable(); }
}
