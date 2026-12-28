package com.helphub.validation;

import java.time.LocalDate;

public final class CampaignWindow {
    private CampaignWindow() {}
    public static boolean isOpen(String status, LocalDate start, LocalDate end, LocalDate today) {
        return ("ACTIVE".equals(status)||"UPCOMING".equals(status)) && start!=null && end!=null
                && !start.isAfter(today) && !end.isBefore(today);
    }
    public static String initialStatus(LocalDate start,LocalDate end,LocalDate today) {
        if (end.isBefore(today)) return "COMPLETED";
        return start.isAfter(today)?"UPCOMING":"ACTIVE";
    }
}
