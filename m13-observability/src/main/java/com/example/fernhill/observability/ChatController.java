package com.example.fernhill.observability;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ChatController {

    private final WorkshopAssistant assistant;

    ChatController(WorkshopAssistant assistant) {
        this.assistant = assistant;
    }

    @PostMapping("/chat")
    String chat(@RequestBody String message) {
        return assistant.chat(message);
    }
}
