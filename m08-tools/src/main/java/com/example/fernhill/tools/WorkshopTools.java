package com.example.fernhill.tools;

import com.example.fernhill.tools.WorkshopCalendar.Booking;
import com.example.fernhill.tools.WorkshopCalendar.ServiceType;
import com.example.fernhill.tools.WorkshopCalendar.SlotTakenException;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import dev.langchain4j.exception.ToolErrorVisibleToLlm;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Function;
import org.springframework.stereotype.Component;

@Component
class WorkshopTools {

    private final WorkshopCalendar calendar;

    WorkshopTools(WorkshopCalendar calendar) {
        this.calendar = calendar;
    }

    @Tool("Returns the free workshop slots of one day")
    List<LocalDateTime> freeSlots(@P("the day, for example 2027-03-15") String day) {
        return calendar.freeSlots(parse(day, LocalDate::parse));
    }

    @Tool(value = "Books a workshop slot for the current customer", requiresApproval = true)
    Booking bookSlot(
            @P("a slot returned by freeSlots, for example 2027-03-15T09:00") String slot,
            @P("BASIC takes one day, FULL takes three days") ServiceType type,
            @ToolMemoryId String customerId) { // set by the application, invisible to the model
        try {
            return calendar.book(customerId, parse(slot, LocalDateTime::parse), type);
        } catch (SlotTakenException e) {
            throw ToolErrorVisibleToLlm.from(e.getMessage() + ". Look up the free slots again.");
        }
    }

    /** Dates arrive as text: a LocalDate parameter of a tool method cannot be read by LangChain4j 1.25.0. */
    private static <T> T parse(String text, Function<String, T> parser) {
        try {
            return parser.apply(text);
        } catch (DateTimeParseException e) {
            throw ToolErrorVisibleToLlm.from("'" + text + "' is not an ISO date such as 2027-03-15 or 2027-03-15T09:00.");
        }
    }
}
