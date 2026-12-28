package com.helphub.security;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

public final class SigningKeys {
    private SigningKeys() {}

    public static byte[] keyBytes(String configuredSecret) {
        if (configuredSecret == null || configuredSecret.isBlank()) {
            byte[] generated = new byte[32];
            new SecureRandom().nextBytes(generated);
            return generated;
        }
        byte[] bytes = configuredSecret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalArgumentException("HELPHUB_JWT_SECRET must contain at least 32 UTF-8 bytes.");
        }
        return bytes;
    }
}
