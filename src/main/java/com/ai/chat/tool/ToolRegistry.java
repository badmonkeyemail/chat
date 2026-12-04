package com.ai.chat.tool;

import org.springframework.stereotype.Component;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Single registration point for Spring-managed Java tool beans. */
@Component
public class ToolRegistry {
    private final Map<String, Object> tools = new ConcurrentHashMap<>();

    public ToolRegistry(List<JavaTool> discoveredTools) {
        if (discoveredTools != null) {
            discoveredTools.forEach(tool -> register(tool.toolGroup(), tool.toolObject()));
        }
    }

    public void register(String name, Object tool) {
        if (name == null || name.isBlank() || tool == null) {
            throw new IllegalArgumentException("Tool name and instance are required");
        }
        Object previous = tools.putIfAbsent(name, tool);
        if (previous != null && previous != tool) {
            throw new IllegalStateException("Duplicate Java tool group: " + name);
        }
    }

    public Collection<Object> tools() { return List.copyOf(tools.values()); }
    public List<String> names() { return List.copyOf(tools.keySet()); }
}
