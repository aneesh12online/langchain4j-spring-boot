package com.example.fernhill.memory;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.memory.ChatMemoryAccess;
import dev.langchain4j.service.spring.AiService;

@AiService
public interface ShopAssistant extends ChatMemoryAccess {

    @SystemMessage("You are the shop assistant of Fernhill Cycles.")
    String chat(@MemoryId String conversationId, @UserMessage String message);
}
