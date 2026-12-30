
package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.repository.AppUserRepository;
import com.helphub.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AuthValidationTest {

    private final AppUserRepository users = mock(AppUserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final JwtService jwt = mock(JwtService.class);
    private final AuthController controller = new AuthController(users, encoder, jwt);

    @Test
    void rejectsInvalidEmailAndPrivilegedRegistration() {
        assertEquals(400, controller.register(Map.of(
                "fullName", "Test",
                "email", "wrong",
                "password", "password123")).getStatusCode().value());

        assertEquals(400, controller.register(Map.of(
                "fullName", "Test",
                "email", "a@example.test",
                "password", "password123",
                "role", "ADMIN")).getStatusCode().value());

        verifyNoInteractions(users, encoder, jwt);
    }

    @Test
    void duplicateEmailAndInvalidLoginDoNotRevealExtraData() {
        when(users.existsByEmail("a@example.test")).thenReturn(true);

        assertEquals(409, controller.register(Map.of(
                "fullName", "Test",
                "email", " A@example.test ",
                "password", "password123")).getStatusCode().value());

        assertEquals(401, controller.login(Map.of(
                "email", "invalid",
                "password", "password123")).getStatusCode().value());

        verify(encoder, never()).encode(anyString());
        verify(users, never()).save(any(AppUser.class));
    }

    @Test
    void successfulRegistrationStoresEncodedPasswordAndNormalizedIdentity() {
        when(encoder.encode("password123")).thenReturn("encoded");
        when(jwt.create("a@example.test", "DONOR")).thenReturn("signed-token");

        var response = controller.register(Map.of(
                "fullName", " Test ",
                "email", " A@example.test ",
                "password", "password123",
                "role", " donor "));

        assertEquals(200, response.getStatusCode().value());

        var captured = org.mockito.ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(captured.capture());

        assertEquals("encoded", captured.getValue().getPassword());
        assertEquals("Test", captured.getValue().getFullName());
        assertEquals("a@example.test", captured.getValue().getEmail());
        assertEquals("DONOR", captured.getValue().getRole());
    }

    @Test
    void rejectsMissingRegistrationBodyAndInvalidPassword() {
        assertEquals(400, controller.register(null).getStatusCode().value());

        assertEquals(400, controller.register(Map.of(
                "fullName", "Test",
                "email", "test@example.test",
                "password", "short")).getStatusCode().value());

        verifyNoInteractions(users, encoder, jwt);
    }

    @Test
    void registrationHandlesDatabaseDuplicateEmailConflict() {
        when(encoder.encode("password123")).thenReturn("encoded");
        doThrow(new DataIntegrityViolationException("Duplicate email"))
                .when(users).save(any(AppUser.class));

        var response = controller.register(Map.of(
                "fullName", "Test",
                "email", "test@example.test",
                "password", "password123"));

        assertEquals(409, response.getStatusCode().value());
        verify(users).save(any(AppUser.class));
        verify(jwt, never()).create(anyString(), anyString());
    }

    @Test
    void successfulLoginReturnsJwtAndAccountDetails() {
        AppUser account = new AppUser();
        account.setFullName("Test Donor");
        account.setEmail("test@example.test");
        account.setPassword("encoded-password");
        account.setRole("DONOR");

        when(users.findByEmail("test@example.test"))
                .thenReturn(Optional.of(account));
        when(encoder.matches("password123", "encoded-password")).thenReturn(true);
        when(jwt.create("test@example.test", "DONOR")).thenReturn("signed-token");

        var response = controller.login(Map.of(
                "email", " TEST@example.test ",
                "password", "password123"));

        assertEquals(200, response.getStatusCode().value());

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) response.getBody();

        assertNotNull(result);
        assertEquals("signed-token", result.get("token"));
        assertEquals("Test Donor", result.get("fullName"));
        assertEquals("test@example.test", result.get("email"));
        assertEquals("DONOR", result.get("role"));

        verify(encoder).matches("password123", "encoded-password");
        verify(jwt).create("test@example.test", "DONOR");
    }

    @Test
    void loginRejectsUnknownAccountAndWrongPassword() {
        when(users.findByEmail("missing@example.test"))
                .thenReturn(Optional.empty());

        AppUser account = new AppUser();
        account.setEmail("test@example.test");
        account.setPassword("encoded-password");
        account.setFullName("Test");
        account.setRole("DONOR");

        when(users.findByEmail("test@example.test"))
                .thenReturn(Optional.of(account));
        when(encoder.matches("wrongpass123", "encoded-password"))
                .thenReturn(false);

        assertEquals(401, controller.login(Map.of(
                "email", "missing@example.test",
                "password", "password123")).getStatusCode().value());

        assertEquals(401, controller.login(Map.of(
                "email", "test@example.test",
                "password", "wrongpass123")).getStatusCode().value());

        verify(jwt, never()).create(anyString(), anyString());
    }
@Test
void loginRejectsMissingBodyAndInvalidPassword() {
    assertEquals(401, controller.login(null).getStatusCode().value());

    assertEquals(401, controller.login(Map.of(
            "email", "test@example.test",
            "password", "short")).getStatusCode().value());

    verify(users).findByEmail("test@example.test");
    verifyNoInteractions(encoder, jwt);
}
}
