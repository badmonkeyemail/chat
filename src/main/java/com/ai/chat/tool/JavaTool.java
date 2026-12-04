package com.ai.chat.tool;

/** Marker contract for Spring-managed Java tool beans with LangChain4j @Tool methods. */
public interface JavaTool {
    String toolGroup();
    Object toolObject();
}
