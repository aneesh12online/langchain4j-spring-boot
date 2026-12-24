package com.example.fernhill.aiservices;

import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.spring.AiService;

import static dev.langchain4j.service.spring.AiServiceWiringMode.EXPLICIT;

@AiService(wiringMode = EXPLICIT, chatModel = "${fernhill.classifier.chat-model-bean:openAiChatModel}")
public interface QuestionClassifier {

    enum Topic { SALES, WORKSHOP, OTHER }

    @UserMessage("""
            Classify this message to a bicycle shop.
            SALES: buying a bike, parts or accessories.
            WORKSHOP: repairs, servicing, bookings.
            OTHER: anything else.
            Message: {{it}}
            """)
    Topic classify(String message);
}
