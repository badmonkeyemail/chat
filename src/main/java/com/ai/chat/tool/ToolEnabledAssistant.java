package com.ai.chat.tool;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

/** LangChain4j AI Service contract with separate, dynamically templated system/user messages. */
public interface ToolEnabledAssistant {
    @SystemMessage("{{systemPrompt}}")
    @UserMessage("{{userMessage}}")
    String chat(@V("systemPrompt") String systemPrompt, @V("userMessage") String userMessage);
}
