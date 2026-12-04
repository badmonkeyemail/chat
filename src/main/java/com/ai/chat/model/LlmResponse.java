package com.ai.chat.model;

/** Normalized response returned by every configured LLM provider. */
public record LlmResponse(
        String content,
        String provider,
        String model,
        String finishReason
) {
    public static LlmResponse of(String content, String provider) {
        return new LlmResponse(content, provider, null, null);
    }
}
