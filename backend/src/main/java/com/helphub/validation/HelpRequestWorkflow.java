package com.helphub.validation;

import java.util.Set;

public final class HelpRequestWorkflow {
    private static final Set<String> STATUSES = Set.of("PENDING","APPROVED","REJECTED","COMPLETED");
    private HelpRequestWorkflow() {}

    public static boolean supported(String next) {
        return next != null && STATUSES.contains(next);
    }

    public static boolean requesterCanCancel(String current, String assignedNgo, String assignedVolunteer) {
        return "PENDING".equals(current) && assignedNgo == null && assignedVolunteer == null;
    }

    public static boolean ngoTransition(String current,String next) {
        return "PENDING".equals(current) && ("APPROVED".equals(next) || "REJECTED".equals(next))
                || "APPROVED".equals(current) && "COMPLETED".equals(next);
    }
}
