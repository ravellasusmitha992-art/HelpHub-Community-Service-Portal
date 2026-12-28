package com.helphub.dto;

import java.math.BigDecimal;

public record CampaignContributionRequest(BigDecimal amount, boolean anonymous) {
}
