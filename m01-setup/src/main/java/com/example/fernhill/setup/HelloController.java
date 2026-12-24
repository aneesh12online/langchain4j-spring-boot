package com.example.fernhill.setup;

import dev.langchain4j.model.chat.ChatModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class HelloController {

    private final ChatModel chatModel;

    HelloController(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @GetMapping("/hello")
    String hello(@RequestParam(defaultValue = "Suggest a name for a bicycle shop.") String message) {
        return chatModel.chat(message);
    }
}
