package com.example.fernhill.observability;

import dev.langchain4j.service.SystemMessage;

public interface WorkshopAssistant {

    @SystemMessage("You answer questions about workshop bookings. Look up a booking before you talk about it.")
    String chat(String message);
}
