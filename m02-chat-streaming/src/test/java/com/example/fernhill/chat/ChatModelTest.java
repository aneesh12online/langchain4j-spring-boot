package com.example.fernhill.chat;

import com.example.fernhill.chat.BookingRequestExtractor.BookingRequest;
import com.example.fernhill.chat.ProductCopyService.Draft;
import com.example.fernhill.testsupport.FakeOpenAiServer;
import dev.langchain4j.exception.RateLimitException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {"OPENAI_API_KEY=test-key", "langchain4j.open-ai.chat-model.max-retries=0"})
class ChatModelTest {

    static final FakeOpenAiServer openAi = new FakeOpenAiServer();

    @DynamicPropertySource
    static void baseUrl(DynamicPropertyRegistry registry) {
        registry.add("langchain4j.open-ai.chat-model.base-url", openAi::baseUrl);
        registry.add("langchain4j.open-ai.streaming-chat-model.base-url", openAi::baseUrl);
    }

    @AfterAll
    static void stop() {
        openAi.close();
    }

    @BeforeEach
    void reset() {
        openAi.reset();
    }

    @Autowired ProductCopyService copy;
    @Autowired BookingRequestExtractor extractor;
    @Autowired StreamingCopyService streaming;

    @Test
    void returns_text_and_token_usage() {
        openAi.respond("A steel touring bike.");

        Draft draft = copy.write("Fernhill Tourer", 80);

        assertThat(draft).isEqualTo(new Draft("A steel touring bike.", 12, 7, true));
        assertThat(openAi.lastRequest().body())
                .contains("\"role\" : \"system\"").contains("Product: Fernhill Tourer");
    }

    @Test
    void sends_a_json_schema_and_parses_the_answer() {
        openAi.respond("{\"customer\":\"Priya\",\"bike\":\"Fernhill Tourer\",\"service\":\"FULL\"}");

        BookingRequest booking = extractor.extract("Hi, Priya here, my Tourer needs a full service.");

        assertThat(booking).isEqualTo(new BookingRequest("Priya", "Fernhill Tourer", "FULL"));
        assertThat(openAi.lastRequest().body()).contains("json_schema").contains("\"BASIC\"");
    }

    @Test
    void streams_parts_in_order() throws Exception {
        openAi.stream("Light ", "and ", "quick.");
        List<String> parts = new CopyOnWriteArrayList<>();

        String full = streaming.write("Describe the Racer", parts::add).get(10, TimeUnit.SECONDS);

        assertThat(parts).containsExactly("Light ", "and ", "quick.");
        assertThat(full).isEqualTo("Light and quick.");
    }

    @Test
    void maps_http_429_to_a_rate_limit_exception() {
        openAi.fail(429, "slow down");

        assertThatThrownBy(() -> copy.write("Racer", 80)).isInstanceOf(RateLimitException.class);
    }
}
