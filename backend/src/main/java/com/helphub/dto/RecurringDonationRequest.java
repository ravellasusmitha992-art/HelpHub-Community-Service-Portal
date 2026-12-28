package com.helphub.dto;

import java.time.LocalDate;

public record RecurringDonationRequest(
        String donationType,
        String itemOrAmount,
        String frequency,
        LocalDate startDate,
        boolean anonymous) {
}
