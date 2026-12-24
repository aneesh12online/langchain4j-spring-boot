package com.example.fernhill.observability;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.exception.ToolErrorVisibleToLlm;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class BookingTools {

    private static final Map<String, String> STATUS = Map.of(
            "FC-101", "waiting for parts",
            "FC-102", "ready for collection");

    @Tool("Returns the status of a workshop booking")
    public String bookingStatus(String bookingNumber) {
        String status = STATUS.get(bookingNumber);
        if (status == null) {
            throw ToolErrorVisibleToLlm.from("Booking " + bookingNumber + " not found");
        }
        return status;
    }
}
