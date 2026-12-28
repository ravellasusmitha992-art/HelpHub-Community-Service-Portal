package com.helphub.validation;

import java.time.LocalDate;

public record CampaignInput(String title, String description, String location, LocalDate startDate, LocalDate endDate) {
    public static CampaignInput from(String title, String description, String location, LocalDate start, LocalDate end) {
        if (start == null || end == null || end.isBefore(start)) {
            throw new IllegalArgumentException("Enter a valid campaign date range.");
        }
        return new CampaignInput(InputRules.required(title,"Campaign title",150),
                InputRules.required(description,"Campaign description",4000),
                InputRules.required(location,"Location",255),start,end);
    }
}
