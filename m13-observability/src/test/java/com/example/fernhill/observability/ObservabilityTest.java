package com.example.fernhill.observability;

import com.example.fernhill.testsupport.FakeOpenAiServer;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

@SpringBootTest(properties = {"OPENAI_API_KEY=test-key", "langchain4j.open-ai.chat-model.max-retries=0"})
@AutoConfigureMockMvc
@AutoConfigureMetrics
@ExtendWith(OutputCaptureExtension.class)
class ObservabilityTest {

    static final FakeOpenAiServer openAi = new FakeOpenAiServer();

    @DynamicPropertySource
    static void baseUrl(DynamicPropertyRegistry registry) {
        registry.add("langchain4j.open-ai.chat-model.base-url", openAi::baseUrl);
    }

    @AfterAll
    static void stop() {
        openAi.close();
    }

    @Autowired MockMvcTester mvc;
    @Autowired MeterRegistry meters;

    @Test
    void one_question_leaves_metrics_and_a_log_line_without_content(CapturedOutput output) {
        openAi.callTool("bookingStatus", Map.of("bookingNumber", "FC-102")).respond("Your bike is ready.");

        assertThat(mvc.post().uri("/chat").content("Is FC-102 ready? I am Priya.")).hasStatusOk();

        // two model calls with 12 input and 7 output tokens each
        assertThat(meters.get("fernhill.ai.cost").counter().count())
                .isCloseTo(2 * (12 * 1.00 + 7 * 4.00) / 1_000_000, within(1e-12));

        String scrape = scrape();
        assertThat(scrape)
                .contains("gen_ai_client_token_usage_tokens_sum")
                .contains("gen_ai_client_operation_duration_seconds_count")
                .contains("gen_ai_request_model=\"gpt-6-luna\"");

        assertThat(output).contains("outcome=ok modelCalls=2 tools=[bookingStatus]").doesNotContain("Priya");
    }

    private String scrape() {
        try {
            return mvc.get().uri("/actuator/prometheus").exchange().getResponse().getContentAsString();
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
