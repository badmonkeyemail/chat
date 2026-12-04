package com.ai.chat.model;

import dev.langchain4j.model.chat.ChatModel;

/** Unified application-facing LLM contract; LangChain4j remains the provider SPI. */
public interface AiChatService {
    LlmResponse chat(LlmRequest request);

    /** Exposes the LangChain4j model for AiServices and tool orchestration. */
    ChatModel getChatModel();

    /** Stable provider identifier, e.g. open-ai, gemini, ollama. */
    String provider();
}
