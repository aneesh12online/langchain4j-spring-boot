package com.example.fernhill.mcp.server;

import dev.langchain4j.community.mcp.server.McpServer;
import dev.langchain4j.community.mcp.server.transport.JdkHttpMcpServerTransport;
import dev.langchain4j.community.mcp.server.transport.McpHttpAuthenticator;
import dev.langchain4j.community.mcp.server.transport.StdioMcpServerTransport;
import dev.langchain4j.mcp.protocol.McpImplementation;
import java.util.List;

/** Without arguments: stdio. With "http": Streamable HTTP on port 8090, protected by a token. */
public class PartsServer {

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("http")) {
            try (var http = http(8090, System.getenv("PARTS_MCP_TOKEN"))) {
                http.awaitClose();
            }
        } else {
            try (var stdio = new StdioMcpServerTransport(System.in, System.out, server())) {
                stdio.awaitClose();
            }
        }
    }

    public static JdkHttpMcpServerTransport http(int port, String token) {
        return JdkHttpMcpServerTransport.builder()
                .server(server())
                .host("127.0.0.1")
                .port(port)
                .path("/mcp")
                .authenticator(McpHttpAuthenticator.bearerToken(token))
                .virtualThreads(true)
                .build();
    }

    private static McpServer server() {
        McpImplementation info = new McpImplementation();
        info.setName("fernhill-parts");
        info.setVersion("1.0.0");
        return new McpServer(List.of(new PartsTools()), info);
    }
}
