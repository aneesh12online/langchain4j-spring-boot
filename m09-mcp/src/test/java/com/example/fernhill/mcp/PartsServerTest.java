package com.example.fernhill.mcp;

import com.example.fernhill.mcp.server.PartsServer;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.client.transport.http.StreamableHttpMcpTransport;
import dev.langchain4j.mcp.client.transport.stdio.StdioMcpTransport;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PartsServerTest {

    @Test
    void works_over_stdio_as_a_child_process() {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        try (McpClient client = DefaultMcpClient.builder()
                .key("parts")
                .transport(StdioMcpTransport.builder()
                        .command(List.of(java,
                                "-Dlogback.configurationFile=logback-mcp-server.xml",
                                "-cp", System.getProperty("java.class.path"),
                                PartsServer.class.getName()))
                        .build())
                .build()) {

            assertThat(client.executeTool(ToolExecutionRequest.builder()
                    .name("part_stock").arguments("{\"partNumber\":\"BRAKE-PAD-R\"}").build()).resultText())
                    .isEqualTo("0 in stock");
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void rejects_a_wrong_token() {
        try (var server = PartsServer.http(0, "secret")) {
            var transport = StreamableHttpMcpTransport.builder().url(server.endpoint().toString()).build();

            assertThatThrownBy(() -> DefaultMcpClient.builder()
                    .transport(transport).initializationTimeout(Duration.ofSeconds(5)).build())
                    .hasStackTraceContaining("401");
        }
    }
}
