package com.example.fernhill.setup;

import com.example.fernhill.testsupport.FakeOpenAiServer;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "OPENAI_API_KEY=test-key")
@AutoConfigureMockMvc
@ActiveProfiles("openai")
class OpenAiProfileTest {

    static final FakeOpenAiServer openAi = new FakeOpenAiServer();

    @DynamicPropertySource
    static void baseUrl(DynamicPropertyRegistry registry) {
        registry.add("langchain4j.open-ai.chat-model.base-url", openAi::baseUrl);
    }

    @AfterAll
    static void stop() {
        openAi.close();
    }

    @Autowired
    MockMvcTester mvc;

    @Autowired
    ChatModel chatModel;

    @Test
    void sends_the_configured_model_and_key() {
        openAi.respond("Fernhill Cycles");

        assertThat(mvc.get().uri("/hello")).hasStatusOk().bodyText().isEqualTo("Fernhill Cycles");

        assertThat(chatModel).isInstanceOf(OpenAiChatModel.class);
        assertThat(openAi.lastRequest().path()).isEqualTo("/v1/chat/completions");
        assertThat(openAi.lastRequest().header("Authorization")).isEqualTo("Bearer test-key");
        assertThat(openAi.lastRequest().body()).contains("gpt-6-luna").contains("bicycle shop");
    }

    @Test
    void retries_a_failed_request() {
        openAi.reset();
        openAi.fail(503, "overloaded").respond("Second try");

        assertThat(chatModel.chat("Hi")).isEqualTo("Second try");
        assertThat(openAi.requests()).hasSize(2);
    }
}
