package com.helphub.security;

import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

class SigningKeysTest {
    @Test void randomFallbackUsesIndependent256BitKeys() {
        byte[] first = SigningKeys.keyBytes("");
        byte[] second = SigningKeys.keyBytes(null);
        assertEquals(32,first.length);
        assertFalse(Arrays.equals(first,second));
    }
    @Test void configuredSecretsMustMeetMinimumByteLength() {
        assertThrows(IllegalArgumentException.class, () -> SigningKeys.keyBytes("weak"));
        String configured = "A-long-example-key-for-test-only-1234";
        assertArrayEquals(configured.getBytes(StandardCharsets.UTF_8), SigningKeys.keyBytes(configured));
    }
}
