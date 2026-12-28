package com.helphub.validation;

public record HelpRequestInput(String category, String description, String location) {
    public static HelpRequestInput from(String category, String description, String location) {
        return new HelpRequestInput(InputRules.required(category,"Category",255),
                InputRules.required(description,"Description",255),
                InputRules.required(location,"Location",255));
    }
}
