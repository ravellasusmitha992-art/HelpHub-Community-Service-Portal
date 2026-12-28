package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.repository.AppUserRepository;
import com.helphub.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthValidationTest {
    private final AppUserRepository users = mock(AppUserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final JwtService jwt = mock(JwtService.class);
    private final AuthController controller = new AuthController(users, encoder, jwt);

    @Test void rejectsInvalidEmailAndPrivilegedRegistration() {
        assertEquals(400, controller.register(Map.of("fullName","Test","email","wrong","password","password123")).getStatusCode().value());
        assertEquals(400, controller.register(Map.of("fullName","Test","email","a@example.test","password","password123","role","ADMIN")).getStatusCode().value());
        verifyNoInteractions(users, encoder, jwt);
    }

    @Test void duplicateEmailAndInvalidLoginDoNotRevealExtraData() {
        when(users.existsByEmail("a@example.test")).thenReturn(true);
        assertEquals(409, controller.register(Map.of("fullName","Test","email"," A@example.test ","password","password123")).getStatusCode().value());
        assertEquals(401, controller.login(Map.of("email","invalid","password","password123")).getStatusCode().value());
        verify(encoder, never()).encode(anyString());
        verify(users, never()).save(any(AppUser.class));
    }

    @Test void successfulRegistrationStoresEncodedPasswordAndNormalizedIdentity() {
        when(encoder.encode("password123")).thenReturn("encoded");
        when(jwt.create("a@example.test","DONOR")).thenReturn("signed-token");
        var response = controller.register(Map.of("fullName"," Test ","email"," A@example.test ","password","password123","role"," donor "));
        assertEquals(200,response.getStatusCode().value());
        var captured = org.mockito.ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(captured.capture());
        assertEquals("encoded",captured.getValue().getPassword());
        assertEquals("Test",captured.getValue().getFullName());
        assertEquals("a@example.test",captured.getValue().getEmail());
    }
}
