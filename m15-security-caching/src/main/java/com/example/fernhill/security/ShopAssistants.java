package com.example.fernhill.security;

import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.memory.ChatMemoryAccess;
import dev.langchain4j.service.spring.AiService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static dev.langchain4j.service.spring.AiServiceWiringMode.EXPLICIT;

@Configuration
class ShopAssistants {

    /** Personal: has a memory, is never cached. */
    @AiService(wiringMode = EXPLICIT, chatModel = "openAiChatModel", chatMemoryProvider = "chatMemoryProvider")
    interface PersonalAssistant extends ChatMemoryAccess {

        @SystemMessage("You help one customer of Fernhill Cycles.")
        Result<String> chat(@MemoryId String userName, @UserMessage String question);
    }

    /** General: no memory, no customer data, so one answer can serve everybody. */
    @AiService(wiringMode = EXPLICIT, chatModel = "openAiChatModel")
    interface FaqAssistant {

        @SystemMessage("Answer general questions about bicycles in at most three sentences.")
        String answer(String question);
    }

    @Bean
    ChatMemoryProvider chatMemoryProvider() {
        return id -> MessageWindowChatMemory.builder().id(id).maxMessages(20).build();
    }
}
