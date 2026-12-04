package com.ai.chat.config;

import com.ai.chat.model.AiChatService;
import com.ai.chat.service.AiChatServiceFactory;
import dev.langchain4j.mcp.McpToolProvider;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.client.transport.stdio.StdioMcpTransport;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/*
    以freeHire网站提供的MCP为例
    使用客户端的方式连接远程MCP服务
    如果MCP提供http端点，可以改用http方式
 */

@Configuration
public class FreehireMcpConfig {
    // 定义 AI 服务接口
    public interface JobSearchAssistant {
        String chat(String userMessage);
    }

    /**
     * 按 provider（如 ollama / openai）动态构建并缓存带 MCP 工具的 Assistant
     */
    public static class JobSearchAssistantFactory {
        private final AiChatServiceFactory aiChatServiceFactory;
        private final McpToolProvider freehireToolProvider;
        private final Map<String, JobSearchAssistant> cache = new ConcurrentHashMap<>();

        public JobSearchAssistantFactory(
                AiChatServiceFactory aiChatServiceFactory,
                McpToolProvider freehireToolProvider) {
            this.aiChatServiceFactory = aiChatServiceFactory;
            this.freehireToolProvider = freehireToolProvider;
        }

        public JobSearchAssistant get() {
            AiChatService service = aiChatServiceFactory.get();
            return buildOrGet(service);
        }

        public JobSearchAssistant get(String provider) {
            if (provider == null || provider.isBlank()) {
                return get();
            }
            AiChatService service = aiChatServiceFactory.get(provider);
            return buildOrGet(service);
        }

        private JobSearchAssistant buildOrGet(AiChatService service) {
            ChatModel chatModel = service.getChatModel();
            String key = chatModel.getClass().getName() + "@" + System.identityHashCode(chatModel);
            return cache.computeIfAbsent(key, k -> AiServices.builder(JobSearchAssistant.class)
                    .chatModel(chatModel)
                    .toolProvider(freehireToolProvider)
                    .build());
        }
    }

    @Bean(destroyMethod = "close")
    public McpClient freehireMcpClient(
            @Value("${freehire.api-key:}") String freehireApiKey) {

        Map<String, String> env = new HashMap<>(System.getenv());
        if (!freehireApiKey.isBlank()) {
            env.put("FREEHIRE_TOKEN", freehireApiKey);
        }

        // Windows 下调用 npx 需通过 cmd.exe /c
        StdioMcpTransport transport = StdioMcpTransport.builder()
                .command(npxCommand())
                .environment(env)
                .logEvents(true)
                .build();

        return DefaultMcpClient.builder()
                .key("freehire")
                .toolExecutionTimeout(Duration.ofSeconds(60))
                .transport(transport)
                .build();

    }

    private static List<String> npxCommand() {
        boolean win = System.getProperty("os.name").toLowerCase().contains("win");
        return win
                ? List.of("cmd.exe", "/c", "npx", "-y", "freehire-mcp")
                : List.of("npx", "-y", "freehire-mcp");
    }

    @Bean
    public McpToolProvider freehireToolProvider(McpClient freehireMcpClient) {
        return McpToolProvider.builder()
                .mcpClients(freehireMcpClient)
                // 只暴露职位搜索与详情工具，过滤掉 cv_*、experience_* 等无关工具，大幅提速
                .filter((mcpClient, toolSpecification) ->
                        toolSpecification.name().startsWith("job") ||
                                toolSpecification.name().contains("search"))
                .build();
    }

    @Bean
    public JobSearchAssistantFactory jobSearchAssistantFactory(
            AiChatServiceFactory aiChatServiceFactory,
            McpToolProvider freehireToolProvider) {
        return new JobSearchAssistantFactory(aiChatServiceFactory, freehireToolProvider);
    }

    @Bean
    public JobSearchAssistant jobSearchAssistant(JobSearchAssistantFactory jobSearchAssistantFactory) {
        // 默认使用 ai.provider 指定的模型（本地 ollama 或远程 openai）
        return jobSearchAssistantFactory.get();
    }

}
