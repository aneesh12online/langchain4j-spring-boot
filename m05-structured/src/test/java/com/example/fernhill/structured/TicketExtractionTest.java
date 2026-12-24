package com.example.fernhill.structured;

import com.example.fernhill.structured.RepairTicket.Urgency;
import dev.langchain4j.exception.AuthenticationException;
import dev.langchain4j.exception.RateLimitException;
import dev.langchain4j.guardrail.OutputGuardrailException;
import dev.langchain4j.model.chat.Capability;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.test.mock.MockChatModel;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static dev.langchain4j.test.LangChain4jAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "OPENAI_API_KEY=test-key")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class TicketExtractionTest {

    static final String GOOD = """
            {"bike":"Fernhill Tourer","problems":["front brake rubs"],"urgency":"SAFETY","estimatedMinutes":30}""";
    static final String BAD_MINUTES = """
            {"bike":"Fernhill Tourer","problems":["front brake rubs"],"urgency":"SAFETY","estimatedMinutes":9000}""";

    static MockChatModel script;

    @TestBean
    ChatModel chatModel;

    /** Delegates to the script of the current test. */
    static ChatModel chatModel() {
        return new ChatModel() {
            @Override
            public ChatResponse chat(ChatRequest request) {
                return script.chat(request);
            }

            @Override
            public Set<Capability> supportedCapabilities() {
                return Set.of(Capability.RESPONSE_FORMAT_JSON_SCHEMA);
            }
        };
    }

    @Autowired TicketExtractor extractor;
    @Autowired MockMvcTester mvc;

    @Test
    void returns_a_typed_ticket() {
        script = MockChatModel.thatResponds(GOOD);

        assertThat(extractor.extract("My front brake rubs on the Tourer.")).isEqualTo(
                new RepairTicket("Fernhill Tourer", List.of("front brake rubs"), Urgency.SAFETY, 30));
        assertThat(script.lastRequest().responseFormat().jsonSchema().name()).isEqualTo("RepairTicket");
    }

    @Test
    void asks_the_model_to_repair_an_invalid_ticket() {
        script = MockChatModel.thatResponds(BAD_MINUTES).thenResponds(GOOD);

        assertThat(extractor.extract("brake").estimatedMinutes()).isEqualTo(30);
        assertThat(script.lastRequest())
                .hasLastUserMessageContaining("estimatedMinutes must be less than or equal to 480");
    }

    @Test
    void gives_up_after_the_allowed_retries() {
        script = MockChatModel.thatResponds(BAD_MINUTES).thenRepeats();

        assertThatThrownBy(() -> extractor.extract("brake")).isInstanceOf(OutputGuardrailException.class);
        assertThat(script.requests()).hasSize(2); // maxRetries = 2 means two attempts, not three
    }

    @Test
    void maps_failures_to_problem_details() {
        script = MockChatModel.thatResponds(BAD_MINUTES).thenRepeats();
        assertThat(mvc.post().uri("/tickets").content("brake")).hasStatus(422);

        script = MockChatModel.thatFails(new RateLimitException("429 from provider, key sk-secret"));
        assertThat(mvc.post().uri("/tickets").content("brake")).hasStatus(503)
                .bodyText().doesNotContain("sk-secret");

        script = MockChatModel.thatFails(new AuthenticationException("bad key"));
        assertThat(mvc.post().uri("/tickets").content("brake")).hasStatus(502);
    }
}
