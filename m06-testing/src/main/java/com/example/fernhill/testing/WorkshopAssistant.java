package com.example.fernhill.testing;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.spring.AiService;

@AiService
public interface WorkshopAssistant {

    @SystemMessage("""
            You answer questions about workshop bookings at Fernhill Cycles.
            Look up a booking before you talk about it. Never guess a status.
            """)
    String chat(String message);
}
