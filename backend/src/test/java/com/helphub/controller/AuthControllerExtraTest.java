
package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.repository.AppUserRepository;
import com.helphub.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthControllerExtraTest {

    AppUserRepository repo = mock(AppUserRepository.class);
    PasswordEncoder encoder = mock(PasswordEncoder.class);
    JwtService jwt = mock(JwtService.class);
    AuthController controller = new AuthController(repo, encoder, jwt);

    @Test
    void registerRejectsNullBody() {
        ResponseEntity<?> response = controller.register(null);
        assertEquals(400, response.getStatusCode().value());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(repo.existsByEmail("user@test.com")).thenReturn(true);

        ResponseEntity<?> response = controller.register(Map.of(
                "fullName", "Test User",
                "email", "user@test.com",
                "role", "VOLUNTEER",
                "password", "Password123"
        ));

        assertEquals(409, response.getStatusCode().value());
    }

    @Test
    void registerHandlesDatabaseDuplicate() {
        when(repo.existsByEmail("user@test.com")).thenReturn(false);
        when(encoder.encode("Password123")).thenReturn("encoded");
        when(repo.save(any(AppUser.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        ResponseEntity<?> response = controller.register(Map.of(
                "fullName", "Test User",
                "email", "user@test.com",
                "role", "VOLUNTEER",
                "password", "Password123"
        ));

        assertEquals(409, response.getStatusCode().value());
    }

    @Test
    void loginRejectsUnknownAccount() {
        when(repo.findByEmail("user@test.com")).thenReturn(Optional.empty());

        ResponseEntity<?> response = controller.login(Map.of(
                "email", "user@test.com",
                "password", "Password123"
        ));

        assertEquals(401, response.getStatusCode().value());
    }

    @Test
    void loginRejectsWrongPassword() {
        AppUser user = new AppUser();
        user.setPassword("encoded");

        when(repo.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(encoder.matches("Password123", "encoded")).thenReturn(false);

        ResponseEntity<?> response = controller.login(Map.of(
                "email", "user@test.com",
                "password", "Password123"
        ));

        assertEquals(401, response.getStatusCode().value());
    }

    @Test
    void loginRejectsNullBody() {
        ResponseEntity<?> response = controller.login(null);
        assertEquals(401, response.getStatusCode().value());
    }
}
