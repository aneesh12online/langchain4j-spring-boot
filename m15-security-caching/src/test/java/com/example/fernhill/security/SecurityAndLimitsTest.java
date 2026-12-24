package com.example.fernhill.security;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import dev.langchain4j.test.mock.MockChatModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static dev.langchain4j.test.LangChain4jAssertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

@SpringBootTest(properties = {"OPENAI_API_KEY=test-key",
        "fernhill.limits.questions-per-minute=3", "fernhill.limits.tokens-per-day=100"})
@AutoConfigureMockMvc
class SecurityAndLimitsTest {

    static MockChatModel script;

    @TestBean(name = "openAiChatModel")
    ChatModel chatModel;

    static ChatModel chatModel() {
        return new ScriptedChatModel(() -> script);
    }

    @Autowired MockMvcTester mvc;

    @Test
    void anonymous_requests_never_reach_the_model() {
        script = MockChatModel.thatResponds("unused");

        assertThat(mvc.post().uri("/chat").content("Hi")).hasStatus(401);
        assertThat(script.requests()).isEmpty();
    }

    @Test
    void users_do_not_see_each_other_and_can_delete_their_history() {
        script = MockChatModel.thatResponds("Hello.").thenRepeats();

        post("/chat", "anna", "My lock code is 4711");
        post("/chat", "ben", "What is the lock code?");
        assertThat(script.lastRequest().messages().toString()).doesNotContain("4711");

        assertThat(mvc.delete().uri("/chat").with(user("anna"))).hasStatus(204);
        post("/chat", "anna", "What did I tell you?");
        assertThat(script.lastRequest().messages().toString()).doesNotContain("4711");
    }

    @Test
    void the_same_general_question_is_answered_from_the_cache() {
        script = MockChatModel.thatResponds("About 7 bar.");

        assertThat(post("/faq", "cleo", "What tyre pressure?")).bodyText().isEqualTo("About 7 bar.");
        assertThat(post("/faq", "dora", "  what  TYRE pressure")).bodyText().isEqualTo("About 7 bar.");
        assertThat(script.requests()).hasSize(1);
    }

    @Test
    void the_fourth_question_in_a_minute_is_refused() {
        script = MockChatModel.thatResponds("Hello.").thenRepeats();

        for (int i = 0; i < 3; i++) {
            assertThat(post("/chat", "emil", "Hi")).hasStatusOk();
        }
        assertThat(post("/chat", "emil", "Hi")).hasStatus(429);
        assertThat(post("/chat", "finn", "Hi")).hasStatusOk();
    }

    @Test
    void the_daily_token_budget_ends_the_day() {
        script = MockChatModel.thatResponds(ChatResponse.builder()
                .aiMessage(AiMessage.from("A long answer")).tokenUsage(new TokenUsage(60, 60)).build());

        assertThat(post("/chat", "gina", "Hi")).hasStatusOk();
        assertThat(post("/chat", "gina", "Hi")).hasStatus(429);
        assertThat(script.requests()).hasSize(1);
    }

    @Test
    void very_long_input_is_refused_before_the_call() {
        script = MockChatModel.thatResponds("unused");

        assertThat(post("/chat", "hugo", "x".repeat(1001))).hasStatus(413);
        assertThat(script.requests()).isEmpty();
    }

    private MvcTestResult post(String path, String user, String text) {
        return mvc.post().uri(path).with(user(user)).content(text).exchange();
    }
}
