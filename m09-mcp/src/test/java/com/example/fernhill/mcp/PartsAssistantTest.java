package com.example.fernhill.mcp;

import com.example.fernhill.mcp.server.PartsServer;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.community.mcp.server.transport.JdkHttpMcpServerTransport;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.test.mock.MockChatModel;
import dev.langchain4j.test.service.AiServiceCapture;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;

import static dev.langchain4j.test.LangChain4jAssertions.assertThat;
import static dev.langchain4j.test.service.AiServiceCapture.capture;

/** The assistant talks to a real MCP server over HTTP. Only the language model is scripted. */
@SpringBootTest(properties = {"OPENAI_API_KEY=test-key", "fernhill.parts.mcp-token=secret"})
class PartsAssistantTest {

    static final JdkHttpMcpServerTransport server = PartsServer.http(0, "secret");

    static MockChatModel script = MockChatModel
            .thatCallsTool("part_stock", Map.of("partNumber", "CHAIN-11"))
            .thenResponds("We have 14.");

    @DynamicPropertySource
    static void url(DynamicPropertyRegistry registry) {
        registry.add("fernhill.parts.mcp-url", () -> server.endpoint().toString());
    }

    @AfterAll
    static void stop() {
        server.close();
    }

    @TestBean(name = "openAiChatModel")
    ChatModel chatModel;

    static ChatModel chatModel() {
        return script;
    }

    @Autowired PartsAssistant assistant;
    @Autowired McpClient partsClient;

    @Test
    void calls_the_remote_tool() {
        AiServiceCapture capture = capture(() -> assistant.chat("Do we have CHAIN-11?"));

        assertThat(capture).hasToolExecuted("part_stock").hasNoFailedToolExecutions();
        assertThat(script.lastRequest().messages().getLast().toString()).contains("14 in stock");
        assertThat(script.lastRequest().toolSpecifications()).extracting(ToolSpecification::name)
                .containsExactly("part_stock");
        assertThat(partsClient.listTools()).extracting(ToolSpecification::name)
                .containsExactlyInAnyOrder("part_stock", "order_part");
    }
}
