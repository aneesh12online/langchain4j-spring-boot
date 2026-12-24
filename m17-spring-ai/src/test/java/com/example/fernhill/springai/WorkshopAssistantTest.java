package com.example.fernhill.springai;

import com.example.fernhill.testsupport.FakeOpenAiServer;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "OPENAI_API_KEY=test-key")
class WorkshopAssistantTest {

    static final FakeOpenAiServer openAi = new FakeOpenAiServer();

    @DynamicPropertySource
    static void baseUrl(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.openai.base-url", openAi::baseUrl);
    }

    @AfterAll
    static void stop() {
        openAi.close();
    }

    @Autowired
    WorkshopAssistant assistant;

    @Test
    void calls_the_tool_and_remembers_the_conversation() {
        openAi.callTool("bookingStatus", Map.of("bookingNumber", "FC-102"))
                .respond("Your bike is ready.").respond("You asked about FC-102.");

        assertThat(assistant.chat("c1", "Is FC-102 done?")).isEqualTo("Your bike is ready.");
        assertThat(openAi.lastRequest().body()).contains("ready for collection");

        assertThat(assistant.chat("c1", "What did I ask?")).isEqualTo("You asked about FC-102.");
        assertThat(openAi.lastRequest().body()).contains("Is FC-102 done?");
    }
}
