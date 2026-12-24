package com.example.fernhill.aiservices;

import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.service.spring.AiService;

import static dev.langchain4j.service.spring.AiServiceWiringMode.EXPLICIT;

@AiService(wiringMode = EXPLICIT, chatModel = "openAiChatModel")
public interface ShopAssistant {

    @SystemMessage(fromResource = "prompts/shop-assistant.txt")
    Result<String> answer(@V("shop") String shop, @V("maxSentences") int maxSentences, @UserMessage String question);

    @SystemMessage("You translate customer messages. Return only the translation.")
    @UserMessage("Translate into {{language}}:\n{{text}}")
    String translate(@V("text") String text, @V("language") String language);
}
