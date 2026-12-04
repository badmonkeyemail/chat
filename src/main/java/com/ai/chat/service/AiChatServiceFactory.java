package com.ai.chat.service;

import com.ai.chat.model.AiChatService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 使用方式（Controller / 其他 Service 里）

 *     private final AiChatServiceFactory factory;

 * 方式 A：始终用默认模型（最简单）
 *     factory.get()   // 用配置的默认模型

 * 方式 B：请求时动态切换
 *     factory.get(provider);

 * 方式 C：带系统提示
 *     factory.get("openai")

 */

@Service
public class AiChatServiceFactory {

    private final Map<String, AiChatService> services;
    private final String defaultProvider;

    public AiChatServiceFactory(
            Map<String, AiChatService> services,   // Spring 会自动把所有实现了 AiChatService 的 bean 注入进来
            @Value("${ai.provider:open-ai}") String defaultProvider) {
        this.services = services;
        this.defaultProvider = defaultProvider;
    }

    /**
     * 获取默认模型
     */
    public AiChatService get() {
        return get(defaultProvider);
    }

    /**
     * 按名字切换模型
     * @param provider  ollama / openai / 以后新增的名字
     */
    public AiChatService get(String provider) {
        AiChatService service = services.get(provider);
        if (service == null) {
            throw new IllegalArgumentException("不支持的 AI 提供商: " + provider +
                    "，当前可用: " + services.keySet());
        }
        return service;
    }

    /**
     * 查看当前有哪些可用模型
     */
    public Map<String, AiChatService> available() {
        return services;
    }
}
