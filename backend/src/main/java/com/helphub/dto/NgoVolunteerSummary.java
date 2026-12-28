package com.helphub.dto;

import java.util.List;

public record NgoVolunteerSummary(
        String email,
        String fullName,
        List<String> assignedTasks,
        boolean available) {
}
