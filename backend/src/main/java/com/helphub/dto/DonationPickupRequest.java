package com.helphub.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record DonationPickupRequest(
        String address,
        LocalDate preferredDate,
        LocalTime preferredTime) {
}
