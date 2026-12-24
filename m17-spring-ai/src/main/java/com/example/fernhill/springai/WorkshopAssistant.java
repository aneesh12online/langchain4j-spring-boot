package com.example.fernhill.springai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.stereotype.Service;

/** The assistant of chapters 4 to 7, written with Spring AI. */
@Service
class WorkshopAssistant {

    private final ChatClient chatClient;

    WorkshopAssistant(ChatClient.Builder builder, SessionService sessions, BookingTools tools) {
        this.chatClient = builder
                .defaultSystem("""
                        You answer questions about workshop bookings at Fernhill Cycles.
                        Look up a booking before you talk about it. Never guess a status.
                        """)
                .defaultTools(tools)
                .defaultAdvisors(SessionAdvisors.builder(sessions).build())
                .build();
    }

    String chat(String conversationId, String message) {
        return chatClient.prompt()
                .user(message)
                .advisors(SessionAdvisors.session(conversationId))
                .call()
                .content();
    }
}
