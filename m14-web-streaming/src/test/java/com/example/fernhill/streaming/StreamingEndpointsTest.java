package com.example.fernhill.streaming;

import com.example.fernhill.testsupport.FakeOpenAiServer;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/** A real server and a real HTTP client, because streaming bugs hide between the two. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "OPENAI_API_KEY=test-key")
class StreamingEndpointsTest {

    static final FakeOpenAiServer openAi = new FakeOpenAiServer();

    @DynamicPropertySource
    static void baseUrl(DynamicPropertyRegistry registry) {
        registry.add("langchain4j.open-ai.streaming-chat-model.base-url", openAi::baseUrl);
    }

    @AfterAll
    static void stop() {
        openAi.close();
    }

    @LocalServerPort
    int port;

    final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void reset() {
        openAi.reset();
    }

    @Test
    void a_flux_becomes_server_sent_events() throws Exception {
        openAi.stream("Oil", " the", " chain.");

        List<String> data = lines(HttpRequest.newBuilder(uri("/advice?question=squeaky")).build());

        assertThat(data).containsExactly(
                "data: {\"text\":\"Oil\"}", "data: {\"text\":\" the\"}", "data: {\"text\":\" chain.\"}");
    }

    @Test
    void named_events_tell_the_client_when_the_answer_is_complete() throws Exception {
        openAi.stream("Oil", " it.");

        assertThat(lines(post("squeaky"))).containsExactly(
                "event:part", "data: {\"text\":\"Oil\"}",
                "event:part", "data: {\"text\":\" it.\"}",
                "event:done", "data: {\"finishReason\":\"STOP\"}");
    }

    @Test
    void a_failure_is_an_event_without_internal_details() throws Exception {
        openAi.fail(500, "secret internal message");

        assertThat(lines(post("squeaky"))).containsExactly(
                "event:failed", "data: {\"message\":\"The answer could not be completed.\"}");
    }

    private HttpRequest post(String question) {
        return HttpRequest.newBuilder(uri("/advice/events"))
                .header("Content-Type", "text/plain")
                .POST(HttpRequest.BodyPublishers.ofString(question)).build();
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private List<String> lines(HttpRequest request) throws IOException, InterruptedException {
        return http.send(request, BodyHandlers.ofLines()).body().filter(line -> !line.isBlank()).toList();
    }
}
