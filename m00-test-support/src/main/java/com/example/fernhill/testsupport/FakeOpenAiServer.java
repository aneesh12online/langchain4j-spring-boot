package com.example.fernhill.testsupport;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Speaks just enough of the OpenAI Chat Completions protocol to test the real HTTP path
 * (starter, properties, RestClient, JSON) without an API key.
 */
public final class FakeOpenAiServer implements AutoCloseable {

    public record Request(String path, Map<String, List<String>> headers, String body) {
        public String header(String name) {
            return headers.entrySet().stream()
                    .filter(e -> e.getKey().equalsIgnoreCase(name))
                    .map(e -> e.getValue().getFirst())
                    .findFirst().orElse(null);
        }
    }

    private record Reply(int status, String contentType, List<String> chunks) {}

    private final HttpServer server;
    private final Queue<Reply> replies = new ArrayDeque<>();
    private final List<Request> requests = new CopyOnWriteArrayList<>();

    public FakeOpenAiServer() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.createContext("/", this::handle);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
    }

    /** Queue a normal, complete answer. */
    public synchronized FakeOpenAiServer respond(String text) {
        replies.add(new Reply(200, "application/json", List.of("""
                {"id":"chatcmpl-1","object":"chat.completion","created":1,"model":"fake-model",
                 "choices":[{"index":0,"message":{"role":"assistant","content":%s},"finish_reason":"stop"}],
                 "usage":{"prompt_tokens":12,"completion_tokens":7,"total_tokens":19}}
                """.formatted(quote(text)))));
        return this;
    }

    /** Queue an answer in which the model asks for one tool call. */
    public synchronized FakeOpenAiServer callTool(String name, Map<String, String> arguments) {
        String json = arguments.entrySet().stream()
                .map(e -> quote(e.getKey()) + ":" + quote(e.getValue()))
                .collect(Collectors.joining(",", "{", "}"));
        replies.add(new Reply(200, "application/json", List.of("""
                {"id":"chatcmpl-1","object":"chat.completion","created":1,"model":"fake-model",
                 "choices":[{"index":0,"message":{"role":"assistant","content":null,"tool_calls":[
                   {"id":"call_1","type":"function","function":{"name":%s,"arguments":%s}}]},
                   "finish_reason":"tool_calls"}],
                 "usage":{"prompt_tokens":12,"completion_tokens":7,"total_tokens":19}}
                """.formatted(quote(name), quote(json)))));
        return this;
    }

    /** Queue a streamed answer, one server-sent event per part. */
    public synchronized FakeOpenAiServer stream(String... parts) {
        List<String> chunks = new CopyOnWriteArrayList<>();
        for (String part : parts) {
            chunks.add("data: {\"id\":\"c\",\"object\":\"chat.completion.chunk\",\"model\":\"fake-model\","
                    + "\"choices\":[{\"index\":0,\"delta\":{\"content\":" + quote(part) + "}}]}\n\n");
        }
        chunks.add("data: {\"id\":\"c\",\"object\":\"chat.completion.chunk\",\"model\":\"fake-model\","
                + "\"choices\":[{\"index\":0,\"delta\":{},\"finish_reason\":\"stop\"}]}\n\n");
        chunks.add("data: [DONE]\n\n");
        replies.add(new Reply(200, "text/event-stream", chunks));
        return this;
    }

    /** Queue an HTTP error. */
    public synchronized FakeOpenAiServer fail(int status, String message) {
        replies.add(new Reply(status, "application/json",
                List.of("{\"error\":{\"message\":" + quote(message) + ",\"type\":\"fake_error\"}}")));
        return this;
    }

    public List<Request> requests() {
        return List.copyOf(requests);
    }

    public Request lastRequest() {
        return requests.getLast();
    }

    public synchronized void reset() {
        replies.clear();
        requests.clear();
    }

    private void handle(HttpExchange exchange) throws IOException {
        requests.add(new Request(exchange.getRequestURI().getPath(),
                Map.copyOf(exchange.getRequestHeaders()),
                new String(exchange.getRequestBody().readAllBytes(), UTF_8)));
        Reply reply;
        synchronized (this) {
            reply = replies.poll();
        }
        if (reply == null) {
            reply = new Reply(500, "application/json", List.of("{\"error\":{\"message\":\"no reply queued\"}}"));
        }
        exchange.getResponseHeaders().add("Content-Type", reply.contentType());
        exchange.sendResponseHeaders(reply.status(), 0);
        try (OutputStream out = exchange.getResponseBody()) {
            for (String chunk : reply.chunks()) {
                out.write(chunk.getBytes(UTF_8));
                out.flush();
            }
        }
    }

    private static String quote(String text) {
        return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + '"';
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
