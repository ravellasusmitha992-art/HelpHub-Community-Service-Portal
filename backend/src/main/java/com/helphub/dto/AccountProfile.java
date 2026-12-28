package com.helphub.dto;

import com.helphub.model.AppUser;

public record AccountProfile(String fullName,String email,String role) {
    public static AccountProfile from(AppUser user){
        return new AccountProfile(user.getFullName(),user.getEmail(),user.getRole());
    }
}
