package com.helphub.validation;

import java.util.List;

public final class VolunteerAvailability {
    public static final List<String> ACTIVE = List.of("ASSIGNED", "IN_PROGRESS");

    private VolunteerAvailability() {}

    public static boolean isActive(String status) {
        return status != null && ACTIVE.contains(status);
    }
}
