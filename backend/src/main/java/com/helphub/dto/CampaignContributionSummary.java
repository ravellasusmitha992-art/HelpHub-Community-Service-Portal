package com.helphub.dto;

import com.helphub.model.Donation;
import com.helphub.validation.DonationRules;
import java.math.BigDecimal;
import java.util.List;

public record CampaignContributionSummary(Long campaignId,long contributionCount,BigDecimal pendingAmount,BigDecimal receivedAmount) {
    public static CampaignContributionSummary from(Long campaignId,List<Donation> donations) {
        long count=0;
        BigDecimal pending=BigDecimal.ZERO,received=BigDecimal.ZERO;
        for(Donation d:donations){
            if(!campaignId.equals(d.getCampaignId()))continue;
            BigDecimal amount=d.getAmount();
            if(!DonationRules.validMoney(amount))continue;
            switch(d.getStatus()==null?"PENDING":d.getStatus()){
                case "PENDING","APPROVED" -> {pending=pending.add(amount);count++;}
                case "RECEIVED","COMPLETED" -> {received=received.add(amount);count++;}
                default -> { }
            }
        }
        return new CampaignContributionSummary(campaignId,count,pending,received);
    }
}
