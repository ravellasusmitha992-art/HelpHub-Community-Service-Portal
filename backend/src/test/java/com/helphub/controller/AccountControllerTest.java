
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

    private final AppUserRepository users = mock(AppUserRepository.class);
    private final AccountController controller = new AccountController(users);

    private AppUser account() {
        AppUser u = new AppUser();
        u.setFullName("Original");
        u.setEmail("user@example.test");
        u.setRole("USER");
        u.setPassword("private-hash");
        when(users.findByEmail(u.getEmail())).thenReturn(Optional.of(u));
        return u;
    }

    @Test
    void profileAndUpdateUseOnlyAuthenticatedAccount() {
        AppUser u = account();
        when(users.findLockedByEmailAndRole(u.getEmail(), u.getRole()))
                .thenReturn(Optional.of(u));
        when(users.save(u)).thenReturn(u);

        assertEquals("Original", controller.profile(() -> u.getEmail()).fullName());

        var updated = controller.update(
                new ProfileUpdate("  Updated name  "), () -> u.getEmail());

        assertEquals("Updated name", updated.fullName());
        assertEquals("USER", updated.role());
        assertEquals(u.getEmail(), updated.email());
        assertEquals("private-hash", u.getPassword());
    }

    @Test
    void blankNameAndUnknownAccountAreRejected() {
        AppUser u = account();

        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> controller.update(new ProfileUpdate(" "), () -> u.getEmail()))
                .getStatusCode().value());

        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> controller.profile(() -> "missing@example.test"))
                .getStatusCode().value());

        verify(users, never()).save(any());
    }

    @Test
    void missingAccountCannotUpdateProfile() {
        when(users.findByEmail("missing@example.test")).thenReturn(Optional.empty());

        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> controller.update(new ProfileUpdate("New Name"),
                        () -> "missing@example.test"))
                .getStatusCode().value());

        verify(users, never()).save(any());
    }

    @Test
    void nullProfileUpdateIsRejected() {
        AppUser u = account();

        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> controller.update(null, () -> u.getEmail()))
                .getStatusCode().value());

        verify(users, never()).findLockedByEmailAndRole(anyString(), anyString());
        verify(users, never()).save(any());
    }

    @Test
    void missingLockedAccountCannotBeUpdated() {
        AppUser u = account();
        when(users.findLockedByEmailAndRole(u.getEmail(), u.getRole()))
                .thenReturn(Optional.empty());

        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> controller.update(new ProfileUpdate("Updated"),
                        () -> u.getEmail()))
                .getStatusCode().value());

        verify(users, never()).save(any());
    }

    @Test
    void profileReturnsAuthenticatedAccountDetails() {
        AppUser u = account();

        var result = controller.profile(() -> u.getEmail());

        assertEquals("Original", result.fullName());
        assertEquals("user@example.test", result.email());
        assertEquals("USER", result.role());
    }

    @Test
    void updateRejectsNameExceedingMaximumLength() {
        AppUser u = account();
        String longName = "A".repeat(256);

        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> controller.update(new ProfileUpdate(longName),
                        () -> u.getEmail()))
                .getStatusCode().value());

        verify(users, never()).findLockedByEmailAndRole(anyString(), anyString());
        verify(users, never()).save(any());
    }

    @Test
    void updatePreservesOtherAccountDetails() {
        AppUser u = account();
        when(users.findLockedByEmailAndRole(u.getEmail(), u.getRole()))
                .thenReturn(Optional.of(u));
        when(users.save(u)).thenReturn(u);

        var result = controller.update(
                new ProfileUpdate("Mahima Updated"), () -> u.getEmail());

        assertEquals("Mahima Updated", result.fullName());
        assertEquals("user@example.test", result.email());
        assertEquals("USER", result.role());
        assertEquals("private-hash", u.getPassword());
        verify(users).save(u);
    }
    @Test
void updateAcceptsNameAtMaximumLength() {
    AppUser u = account();
    when(users.findLockedByEmailAndRole(u.getEmail(), u.getRole()))
            .thenReturn(Optional.of(u));
    when(users.save(u)).thenReturn(u);

    String maxName = "A".repeat(255);

    var result = controller.update(
            new ProfileUpdate(maxName), () -> u.getEmail());

    assertEquals(maxName, result.fullName());
    verify(users).save(u);
}

@Test
void updateDoesNotSaveWhenNameIsNull() {
    AppUser u = account();

    assertEquals(400, assertThrows(ResponseStatusException.class,
            () -> controller.update(new ProfileUpdate(null), () -> u.getEmail()))
            .getStatusCode().value());

    verify(users, never()).findLockedByEmailAndRole(anyString(), anyString());
    verify(users, never()).save(any());
}
}
