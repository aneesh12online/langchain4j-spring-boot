package com.example.fernhill.streaming;

import dev.langchain4j.model.chat.response.StreamingHandle;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Named events, a proper error event, and no more tokens once the browser has gone. */
@RestController
class EventController {

    private static final Logger log = LoggerFactory.getLogger(EventController.class);

    private final AdviceAssistant assistant;

    EventController(AdviceAssistant assistant) {
        this.assistant = assistant;
    }

    @PostMapping(path = "/advice/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter advice(@RequestBody String question) {
        SseEmitter emitter = new SseEmitter(120_000L);
        AtomicBoolean gone = new AtomicBoolean();
        emitter.onCompletion(() -> gone.set(true));
        emitter.onTimeout(() -> gone.set(true));
        emitter.onError(error -> gone.set(true));

        assistant.streamWithEvents(question)
                .onPartialResponseWithContext((part, context) -> {
                    if (gone.get() || !send(emitter, "part", Map.of("text", part.text()))) {
                        stop(context.streamingHandle());
                    }
                })
                .onCompleteResponse(response -> {
                    send(emitter, "done", Map.of("finishReason", String.valueOf(response.finishReason())));
                    emitter.complete();
                })
                .onError(error -> {
                    log.warn("Streaming failed", error);
                    send(emitter, "failed", Map.of("message", "The answer could not be completed."));
                    emitter.complete();
                })
                .start();
        return emitter;
    }

    private static void stop(StreamingHandle handle) {
        log.info("Client has gone, cancelling the model call");
        handle.cancel();
    }

    private static boolean send(SseEmitter emitter, String event, Object data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data, MediaType.APPLICATION_JSON));
            return true;
        } catch (IOException | IllegalStateException e) {
            return false;
        }
    }
}
