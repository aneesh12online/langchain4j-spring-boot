package com.example.fernhill.tools;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;

/** Ordinary business code. It knows nothing about language models. */
@Service
class WorkshopCalendar {

    enum ServiceType { BASIC, FULL }

    record Booking(String customerId, LocalDateTime slot, ServiceType type) {}

    static class SlotTakenException extends RuntimeException {
        SlotTakenException(LocalDateTime slot) {
            super("The slot " + slot + " is not free");
        }
    }

    private static final List<LocalTime> TIMES = List.of(LocalTime.of(9, 0), LocalTime.of(11, 0), LocalTime.of(14, 0));

    private final Map<LocalDateTime, Booking> bookings = new ConcurrentHashMap<>();

    List<LocalDateTime> freeSlots(LocalDate day) {
        return slots(day).filter(slot -> !bookings.containsKey(slot)).toList();
    }

    Booking book(String customerId, LocalDateTime slot, ServiceType type) {
        Booking booking = new Booking(customerId, slot, type);
        boolean exists = slots(slot.toLocalDate()).anyMatch(slot::equals);
        if (!exists || bookings.putIfAbsent(slot, booking) != null) {
            throw new SlotTakenException(slot);
        }
        return booking;
    }

    List<Booking> bookingsOf(String customerId) {
        return bookings.values().stream().filter(b -> b.customerId().equals(customerId)).toList();
    }

    private static Stream<LocalDateTime> slots(LocalDate day) {
        return TIMES.stream().map(day::atTime);
    }
}
