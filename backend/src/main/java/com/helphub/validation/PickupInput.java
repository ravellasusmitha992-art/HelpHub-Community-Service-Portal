package com.helphub.validation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record PickupInput(String address, LocalDate date, LocalTime time) {
    public static PickupInput from(String address, LocalDate date, LocalTime time, LocalDateTime now) {
        String normalized = InputRules.required(address, "Pickup address", 500);
        if (date == null || time == null || !LocalDateTime.of(date, time).isAfter(now)) {
            throw new IllegalArgumentException("Choose a future pickup date and time.");
        }
        return new PickupInput(normalized, date, time);
    }
}
