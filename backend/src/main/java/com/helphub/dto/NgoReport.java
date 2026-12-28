package com.helphub.dto;

import java.math.BigDecimal;
import java.util.Map;

public record NgoReport(
        long totalRequests,
        long approvedRequests,
        long pendingRequests,
        long completedRequests,
        long rejectedRequests,
        long totalDonations,
        BigDecimal monetaryDonations,
        Map<String, Long> donationsByCategory,
        long volunteerParticipants,
        long assignedVolunteerTasks,
        long completedVolunteerTasks) {
}
