package com.helphub.validation;

public record VolunteerTaskInput(String title, String description, String location, String volunteerName) {
    public static VolunteerTaskInput from(String title, String description, String location, String volunteerName) {
        return new VolunteerTaskInput(InputRules.required(title,"Task title",255),
                InputRules.optional(description,"Task description",2000),
                InputRules.required(location,"Location",255),
                InputRules.optional(volunteerName,"Volunteer name",255));
    }
}
