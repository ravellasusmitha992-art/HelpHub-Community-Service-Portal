package com.helphub.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VolunteerAvailabilityTest {

    @Test
    void assignedAndInProgressStatusesAreActive() {
        assertTrue(VolunteerAvailability.isActive("ASSIGNED"));
        assertTrue(VolunteerAvailability.isActive("IN_PROGRESS"));
    }

    @Test
    void completedAndOtherStatusesAreNotActive() {
        assertFalse(VolunteerAvailability.isActive("COMPLETED"));
        assertFalse(VolunteerAvailability.isActive("PENDING"));
        assertFalse(VolunteerAvailability.isActive("CANCELLED"));
    }

    @Test
    void nullStatusIsNotActive() {
        assertFalse(VolunteerAvailability.isActive(null));
    }

    @Test
    void activeStatusesListContainsExpectedValues() {
        assertEquals(2, VolunteerAvailability.ACTIVE.size());
        assertTrue(VolunteerAvailability.ACTIVE.contains("ASSIGNED"));
        assertTrue(VolunteerAvailability.ACTIVE.contains("IN_PROGRESS"));
        assertThrows(UnsupportedOperationException.class,
                () -> VolunteerAvailability.ACTIVE.add("COMPLETED"));
    }
}
