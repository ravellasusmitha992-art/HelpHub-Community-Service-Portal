package com.helphub.security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    @Test void configuredKeyReadsTokensAcrossInstances() {
        String key = "test-only-shared-secret-do-not-deploy-123";
        String token = new JwtService(key).create("donor@example.test","DONOR");
        assertEquals("donor@example.test",new JwtService(key).email(token));
    }
    @Test void differentKeysRejectTokensAndMalformedInput() {
        JwtService original = new JwtService("test-only-original-key-1234567890");
        JwtService another = new JwtService("test-only-different-key-123456789");
        String token = original.create("user@example.test","USER");
        assertThrows(JwtException.class, () -> another.email(token));
        assertThrows(JwtException.class, () -> original.email("invalid.header.payload"));
    }
}
