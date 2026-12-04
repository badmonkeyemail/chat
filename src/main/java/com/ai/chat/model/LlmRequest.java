package com.ai.chat.model;

/** Application-level request independent of any vendor SDK. */
public record LlmRequest(
        String systemPrompt,
        String userMessage
) {
    public LlmRequest {
        if (userMessage == null || userMessage.isBlank()) {
            throw new IllegalArgumentException("userMessage must not be blank");
        }
    }

    public static LlmRequest user(String message) {
        return new LlmRequest(null, message);
    }
}
