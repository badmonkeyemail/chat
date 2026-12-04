package com.ai.chat.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ai.chat.config.FreehireMcpConfig;
import org.springframework.web.bind.annotation.*;

/*
    以freeHire网站提供的MCP为例
    测试前端通过client连接mcp进行请求和过滤
 */

@RestController
@RequestMapping("/mcp")
public class McpController {
    //private final JobSearchAssistant assistant;
    private final FreehireMcpConfig.JobSearchAssistantFactory assistantFactory;

    public McpController(FreehireMcpConfig.JobSearchAssistantFactory assistantFactory) {
        this.assistantFactory = assistantFactory;
    }

    public record JobQueryRequest(String q, String message) {}

    @PostMapping("/job")
    public String search(@RequestBody JobQueryRequest request,
                         @RequestParam(required = false) String provider) {
        String query = (request.q() != null && !request.q().isBlank())
                ? request.q()
                : request.message();
        return assistantFactory.get(provider).chat(query);
    }
}
