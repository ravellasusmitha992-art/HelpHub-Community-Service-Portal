package com.helphub.controller;

import com.helphub.dto.ProfileUpdate;
import com.helphub.model.AppUser;
import com.helphub.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountControllerTest {
    private final AppUserRepository users=mock(AppUserRepository.class);
    private final AccountController controller=new AccountController(users);
    private AppUser account(){
        AppUser u=new AppUser();u.setFullName("Original");u.setEmail("user@example.test");u.setRole("USER");u.setPassword("private-hash");
        when(users.findByEmail(u.getEmail())).thenReturn(Optional.of(u));return u;
    }
    @Test void profileAndUpdateUseOnlyAuthenticatedAccount(){
        AppUser u=account();
        when(users.findLockedByEmailAndRole(u.getEmail(),u.getRole())).thenReturn(Optional.of(u));
        when(users.save(u)).thenReturn(u);
        assertEquals("Original",controller.profile(()->u.getEmail()).fullName());
        var updated=controller.update(new ProfileUpdate("  Updated name  "),()->u.getEmail());
        assertEquals("Updated name",updated.fullName());
        assertEquals("USER",updated.role());assertEquals(u.getEmail(),updated.email());
        assertEquals("private-hash",u.getPassword());
    }
    @Test void blankNameAndUnknownAccountAreRejected(){
        AppUser u=account();
        assertEquals(400,assertThrows(ResponseStatusException.class,()->controller.update(new ProfileUpdate(" "),()->u.getEmail())).getStatusCode().value());
        assertEquals(401,assertThrows(ResponseStatusException.class,()->controller.profile(()->"missing@example.test")).getStatusCode().value());
        verify(users,never()).save(any());
    }
}
