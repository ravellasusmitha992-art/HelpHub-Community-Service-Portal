package com.helphub.validation;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class RecurringDates {
    private RecurringDates() {}

    public static LocalDate nextFuture(LocalDate next,String frequency,LocalDate today) {
        if (next==null || today==null) throw new IllegalArgumentException("Schedule dates are required.");
        if (!"WEEKLY".equals(frequency) && !"MONTHLY".equals(frequency)) {
            throw new IllegalArgumentException("Unsupported recurring frequency.");
        }
        if (next.isAfter(today)) return next;
        if ("WEEKLY".equals(frequency)) {
            return next.plusWeeks(ChronoUnit.DAYS.between(next,today)/7+1);
        }
        do { next=next.plusMonths(1); } while (!next.isAfter(today));
        return next;
    }
}
