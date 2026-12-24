package com.example.fernhill.springai;

import java.util.Map;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
class BookingTools {

    private static final Map<String, String> STATUS = Map.of(
            "FC-101", "waiting for parts",
            "FC-102", "ready for collection");

    @Tool(description = "Returns the status of a workshop booking")
    String bookingStatus(String bookingNumber) {
        return STATUS.getOrDefault(bookingNumber, "Booking " + bookingNumber + " not found");
    }
}
