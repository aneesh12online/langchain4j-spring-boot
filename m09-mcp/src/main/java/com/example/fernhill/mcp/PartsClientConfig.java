package com.example.fernhill.mcp;

import dev.langchain4j.mcp.McpToolProvider;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.client.transport.http.StreamableHttpMcpTransport;
import dev.langchain4j.service.tool.ToolProvider;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PartsClientConfig {

    @Bean(destroyMethod = "close")
    McpClient partsClient(@Value("${fernhill.parts.mcp-url}") String url,
                          @Value("${fernhill.parts.mcp-token}") String token) {
        return DefaultMcpClient.builder()
                .key("parts")
                .transport(StreamableHttpMcpTransport.builder()
                        .url(url)
                        .customHeaders(Map.of("Authorization", "Bearer " + token))
                        .timeout(Duration.ofSeconds(5))
                        .build())
                .initializationTimeout(Duration.ofSeconds(10))
                .toolExecutionTimeout(Duration.ofSeconds(15))
                .build();
    }

    @Bean
    ToolProvider partsTools(McpClient partsClient) {
        return McpToolProvider.builder()
                .mcpClients(partsClient)
                .filterToolNames("part_stock") // an allow list: new server tools stay out until reviewed
                .failIfOneServerFails(true)
                .build();
    }
}
