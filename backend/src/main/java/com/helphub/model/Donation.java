package com.helphub.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
public class Donation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String donorName;
    private String donationType;
    private String itemOrAmount;
    private String donorEmail;
    private String ngoEmail;
    private Long campaignId;
    private boolean anonymous;
    private String status = "PENDING";
    private Instant createdAt;

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getDonorName() {
        return donorName;
    }

    public void setDonorName(String donorName) {
        this.donorName = donorName;
    }

    public String getDonationType() {
        return donationType;
    }

    public void setDonationType(String donationType) {
        this.donationType = donationType;
    }

    public String getItemOrAmount() {
        return itemOrAmount;
    }

    public void setItemOrAmount(String itemOrAmount) {
        this.itemOrAmount = itemOrAmount;
    }

    public String getDonorEmail() {
        return donorEmail;
    }

    public void setDonorEmail(String donorEmail) {
        this.donorEmail = donorEmail;
    }

    public String getNgoEmail() {
        return ngoEmail;
    }

    public void setNgoEmail(String ngoEmail) {
        this.ngoEmail = ngoEmail;
    }

    public Long getCampaignId() {
        return campaignId;
    }

    public void setCampaignId(Long campaignId) {
        this.campaignId = campaignId;
    }

    public boolean isAnonymous() {
        return anonymous;
    }

    public void setAnonymous(boolean anonymous) {
        this.anonymous = anonymous;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public BigDecimal getAmount() {
        if (!"Money".equalsIgnoreCase(donationType) || itemOrAmount == null) {
            return null;
        }
        String normalized = itemOrAmount.trim().replace(",", "");
        normalized = normalized.replaceFirst("(?i)^(?:\\p{Sc}|rs\\.?|inr|usd|eur|gbp)\\s*", "");
        normalized = normalized.replaceFirst("(?i)\\s*(?:inr|usd|eur|gbp)$", "");
        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
