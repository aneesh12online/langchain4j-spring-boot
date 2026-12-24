package com.example.fernhill.security;

import com.example.fernhill.security.ShopAssistants.PersonalAssistant;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.service.Result;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ChatController {

    private final PersonalAssistant assistant;
    private final FaqService faq;
    private final UsageLimiter limiter;

    ChatController(PersonalAssistant assistant, FaqService faq, UsageLimiter limiter) {
        this.assistant = assistant;
        this.faq = faq;
        this.limiter = limiter;
    }

    /** The memory belongs to the signed-in user. The request cannot choose another one. */
    @PostMapping("/chat")
    String chat(@RequestBody String question, Principal user) {
        limiter.check(user.getName(), question);
        Result<String> result = assistant.chat(user.getName(), question);
        limiter.record(user.getName(), result.tokenUsage());
        return result.content();
    }

    @PostMapping("/faq")
    String faq(@RequestBody String question, Principal user) {
        limiter.check(user.getName(), question);
        return faq.answer(question);
    }

    @DeleteMapping("/chat")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void forget(Principal user) {
        ChatMemory memory = assistant.getChatMemory(user.getName());
        if (memory != null) {
            memory.clear(); // also deletes the messages from a persistent store
            assistant.evictChatMemory(user.getName());
        }
    }
}
