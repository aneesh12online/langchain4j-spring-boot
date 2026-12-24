package com.example.fernhill.mcp;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.spring.AiService;

import static dev.langchain4j.service.spring.AiServiceWiringMode.EXPLICIT;

@AiService(wiringMode = EXPLICIT, chatModel = "openAiChatModel", toolProvider = "partsTools")
public interface PartsAssistant {

    @SystemMessage("You answer mechanics' questions about spare parts. Look up the stock, never guess it.")
    String chat(String message);
}
