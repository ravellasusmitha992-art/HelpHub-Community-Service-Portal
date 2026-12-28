package com.helphub.dto;

import com.helphub.validation.HelpRequestInput;
import com.helphub.validation.RequestPriority;

public record HelpRequestUpdate(String category,String description,String location,String priority) {
    public HelpRequestUpdate validated() {
        HelpRequestInput input=HelpRequestInput.from(category,description,location);
        return new HelpRequestUpdate(input.category(),input.description(),input.location(),RequestPriority.normalize(priority));
    }
}
