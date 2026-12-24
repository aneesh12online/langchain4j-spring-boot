package com.example.fernhill.streaming;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
class FluxController {

    /** An object instead of bare text, so that fields can be added later. */
    record Part(String text) {}

    private final AdviceAssistant assistant;

    FluxController(AdviceAssistant assistant) {
        this.assistant = assistant;
    }

    @GetMapping(path = "/advice", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    Flux<Part> advice(@RequestParam String question) {
        return assistant.stream(question).map(Part::new);
    }
}
