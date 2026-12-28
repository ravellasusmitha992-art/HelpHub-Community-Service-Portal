package com.helphub.validation;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecurringDatesTest {
    @Test void advancesWeeklyToStrictlyFutureDate() {
        LocalDate date=LocalDate.of(2026,12,1);
        assertEquals(date.plusWeeks(3),RecurringDates.nextFuture(date,"WEEKLY",date.plusWeeks(2)));
        assertEquals(date,RecurringDates.nextFuture(date,"WEEKLY",date.minusDays(1)));
    }
    @Test void preservesMonthEndRolloverConventions() {
        LocalDate date=LocalDate.of(2026,1,31);
        assertEquals(LocalDate.of(2026,3,28),RecurringDates.nextFuture(date,"MONTHLY",LocalDate.of(2026,3,1)));
        assertThrows(IllegalArgumentException.class,()->RecurringDates.nextFuture(date,"DAILY",date));
    }
}
