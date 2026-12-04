package com.ai.chat.config;

import dev.langchain4j.mcp.McpToolProvider;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.client.transport.stdio.StdioMcpTransport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Freehire MCP client configuration. Java and MCP tools are composed by ToolRegistry. */
@Configuration
public class FreehireMcpConfig {

    @Bean(destroyMethod = "close")
    public McpClient freehireMcpClient(@Value("${freehire.api-key:}") String freehireApiKey) {
        Map<String, String> env = new HashMap<>(System.getenv());
        if (freehireApiKey != null && !freehireApiKey.isBlank()) {
            env.put("FREEHIRE_TOKEN", freehireApiKey);
        }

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
        boolean windows = System.getProperty("os.name").toLowerCase().contains("win");
        return windows
                ? List.of("cmd.exe", "/c", "npx", "-y", "freehire-mcp")
                : List.of("npx", "-y", "freehire-mcp");
    }

    @Bean
    public McpToolProvider freehireToolProvider(McpClient freehireMcpClient) {
        return McpToolProvider.builder()
                .mcpClients(freehireMcpClient)
                .filter((client, tool) ->
                        tool.name().startsWith("job") || tool.name().contains("search"))
                .build();
    }
}
