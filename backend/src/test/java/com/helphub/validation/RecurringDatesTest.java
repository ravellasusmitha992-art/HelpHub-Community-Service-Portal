package com.helphub.validation;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RecurringDatesTest {

    @Test
    void advancesWeeklyToStrictlyFutureDate() {
        LocalDate date = LocalDate.of(2026, 12, 1);
        assertEquals(date.plusWeeks(3),
                RecurringDates.nextFuture(date, "WEEKLY", date.plusWeeks(2)));
        assertEquals(date,
                RecurringDates.nextFuture(date, "WEEKLY", date.minusDays(1)));
    }

    @Test
    void preservesMonthEndRolloverConventions() {
        LocalDate date = LocalDate.of(2026, 1, 31);
        assertEquals(LocalDate.of(2026, 3, 28),
                RecurringDates.nextFuture(date, "MONTHLY", LocalDate.of(2026, 3, 1)));
        assertThrows(IllegalArgumentException.class,
                () -> RecurringDates.nextFuture(date, "DAILY", date));
    }

    @Test
    void rejectsNullScheduleDate() {
        assertThrows(IllegalArgumentException.class,
                () -> RecurringDates.nextFuture(null, "WEEKLY", LocalDate.now()));
    }

    @Test
    void rejectsNullCurrentDate() {
        assertThrows(IllegalArgumentException.class,
                () -> RecurringDates.nextFuture(LocalDate.now(), "WEEKLY", null));
    }

    @Test
    void advancesMonthlyDateUntilStrictlyAfterToday() {
        LocalDate start = LocalDate.of(2026, 1, 15);
        assertEquals(LocalDate.of(2026, 4, 15),
                RecurringDates.nextFuture(start, "MONTHLY", LocalDate.of(2026, 3, 15)));
    }

    @Test
    void preservesAlreadyFutureScheduledDate() {
        LocalDate future = LocalDate.of(2027, 1, 15);
        assertEquals(future,
                RecurringDates.nextFuture(future, "MONTHLY", LocalDate.of(2026, 12, 30)));
    }
}
