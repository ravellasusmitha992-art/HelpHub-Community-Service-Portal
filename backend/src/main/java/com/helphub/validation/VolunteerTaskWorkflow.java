package com.helphub.validation;

import java.util.Set;

public final class VolunteerTaskWorkflow {
    private static final Set<String> STATUSES=Set.of("AVAILABLE","ASSIGNED","IN_PROGRESS","COMPLETED");
    private VolunteerTaskWorkflow() {}

    public static boolean supported(String status) {
        return status != null && STATUSES.contains(status);
    }
    public static boolean administratorTransition(String current,String next) {
        return "AVAILABLE".equals(current) && "IN_PROGRESS".equals(next)
                || "IN_PROGRESS".equals(current) && "COMPLETED".equals(next);
    }
}
