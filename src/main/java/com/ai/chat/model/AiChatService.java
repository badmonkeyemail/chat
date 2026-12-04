package com.ai.chat.model;

import dev.langchain4j.model.chat.ChatModel;

/**
 *  定义大模型统一接口
 */
public interface AiChatService {

    //最简单的对话（只传用户消息）
    String chat(String userMessage);

    //带系统提示的对话
    String chatWithSystem(String systemPrompt, String userMessage);

    //获取底层模型（后续做 Tool Calling 时使用）
    ChatModel getChatModel();

}
