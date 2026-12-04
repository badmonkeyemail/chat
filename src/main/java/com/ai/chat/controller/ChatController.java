package com.ai.chat.controller;

import com.ai.chat.service.AiRouterService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ai")
public class ChatController {

    private final AiRouterService aiRouterService;

    public ChatController(AiRouterService aiRouterService) {
        this.aiRouterService = aiRouterService;
    }

    public record ChatRequest(String provider, String systemPrompt, String message) {}

    /* example
     * 走默认模型（open-ai）：POST /api/chat 传 {"message": "你好"}
     * 临时切到 Gemini：POST /api/chat 传 {"provider": "gemini", "message": "总结这段话"}
     * 临时切到本地 Ollama：POST /api/chat 传 {"provider": "ollama", "systemPrompt": "你是Java专家", "message": "解释线程安全"}
     */
    @PostMapping("/chat")
    public String chat(@RequestBody ChatRequest request) {
        if (request.systemPrompt() != null && !request.systemPrompt().isBlank()) {
            return aiRouterService.getService(request.provider())
                    .chatWithSystem(request.systemPrompt(), request.message());
        }
        return aiRouterService.chat(request.provider(), request.message());
    }
}
