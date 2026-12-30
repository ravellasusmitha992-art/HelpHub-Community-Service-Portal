package com.helphub.controller;

import com.helphub.dto.AccountProfile;
import com.helphub.dto.ProfileUpdate;
import com.helphub.model.AppUser;
import com.helphub.repository.AppUserRepository;
import com.helphub.validation.InputRules;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.security.Principal;

@RestController
@RequestMapping("/api/account")
public class AccountController {
    private final AppUserRepository users;
    public AccountController(AppUserRepository users){this.users=users;}

    @GetMapping
    public AccountProfile profile(Principal principal) {
        return AccountProfile.from(account(principal));
    }

    @PatchMapping
    @Transactional
    public AccountProfile update(@RequestBody ProfileUpdate input,Principal principal) {
        AppUser actor=account(principal);
        if(input==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Profile details are required.");
        final String name;
        try{name=InputRules.required(input.fullName(),"Full name",255);}
        catch(IllegalArgumentException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,e.getMessage());}
        if(name.length()<2)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Full name must contain at least 2 characters.");
        AppUser locked=users.findLockedByEmailAndRole(actor.getEmail(),actor.getRole())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        locked.setFullName(name);
        return AccountProfile.from(users.save(locked));
    }

    private AppUser account(Principal principal) {
        return users.findByEmail(principal.getName()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
