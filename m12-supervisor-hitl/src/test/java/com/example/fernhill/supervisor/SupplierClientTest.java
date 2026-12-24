package com.example.fernhill.supervisor;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

class SupplierClientTest {

    @Test
    void asks_the_remote_agent() throws IOException {
        List<String> received = new CopyOnWriteArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        String url = "http://127.0.0.1:" + server.getAddress().getPort();
        server.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), UTF_8);
            received.add(exchange.getRequestURI() + " " + body);
            String id = body.replaceAll("(?s).*\"id\"\\s*:\\s*(\"[^\"]+\"|\\d+).*", "$1");
            String json = exchange.getRequestMethod().equals("GET") ? card(url) : answer(id);
            byte[] bytes = json.getBytes(UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        try {
            assertThat(new SupplierClient(url).deliveryTime("CHAIN-11")).isEqualTo("In two working days.");
            assertThat(received).hasSize(2);
            assertThat(received.getFirst()).startsWith("/.well-known/agent-card.json");
            assertThat(received.getLast()).contains("SendMessage").contains("When can you deliver CHAIN-11?");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void an_unreachable_supplier_does_not_break_the_application() {
        assertThat(new SupplierClient("http://127.0.0.1:1").deliveryTime("CHAIN-11"))
                .isEqualTo("The supplier cannot be reached at the moment.");
    }

    private static String card(String url) {
        return """
                {"name":"supplier","description":"Answers questions about delivery times","version":"1.0.0",
                 "supportedInterfaces":[{"protocolBinding":"JSONRPC","url":"%s","protocolVersion":"1.0"}],
                 "capabilities":{"streaming":false,"pushNotifications":false},
                 "defaultInputModes":["text"],"defaultOutputModes":["text"],
                 "skills":[{"id":"delivery","name":"Delivery time","description":"Delivery times","tags":["parts"]}]}
                """.formatted(url);
    }

    private static String answer(String id) {
        return """
                {"jsonrpc":"2.0","id":%s,"result":{"task":{"id":"t-1","contextId":"c-1",
                 "status":{"state":"TASK_STATE_COMPLETED"},
                 "artifacts":[{"artifactId":"a-1","parts":[{"text":"In two working days."}]}]}}}
                """.formatted(id);
    }
}
