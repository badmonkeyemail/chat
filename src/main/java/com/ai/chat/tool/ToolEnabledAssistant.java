package com.ai.chat.tool;

/** LangChain4j AI Service contract used for tool-enabled model turns. */
public interface ToolEnabledAssistant {
    String chat(String message);
}
