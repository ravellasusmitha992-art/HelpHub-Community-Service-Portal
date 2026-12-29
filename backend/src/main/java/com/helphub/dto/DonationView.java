package com.helphub.dto;

import com.helphub.model.Donation;
import java.math.BigDecimal;
import java.time.Instant;

public record DonationView(
        Long id,
        String donorName,
        String donationType,
        String itemOrAmount,
        String donorEmail,
        String ngoEmail,
        Long campaignId,
        boolean anonymous,
        String status,
        Instant createdAt,
        BigDecimal amount) {

    public static DonationView forDisplay(Donation donation, boolean authorizedProcessing) {
        boolean hideIdentity = donation.isAnonymous() && !authorizedProcessing;
        return new DonationView(
                donation.getId(),
                hideIdentity ? "Anonymous donor" : donation.getDonorName(),
                donation.getDonationType(),
                donation.getItemOrAmount(),
                authorizedProcessing ? donation.getDonorEmail() : null,
                donation.getNgoEmail(),
                donation.getCampaignId(),
                donation.isAnonymous(),
                donation.getStatus(),
                donation.getCreatedAt(),
                donation.getAmount());
    }
}
