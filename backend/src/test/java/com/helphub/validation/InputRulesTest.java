package com.helphub.validation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InputRulesTest {
    @Test void normalizesEmailsAndPublicRoles() {
        assertEquals("ada@example.test", InputRules.email(" ADA@Example.test "));
        assertEquals("USER", InputRules.publicRole(null));
        assertEquals("DONOR", InputRules.publicRole(" donor "));
        assertThrows(IllegalArgumentException.class, () -> InputRules.publicRole("ADMIN"));
        assertThrows(IllegalArgumentException.class, () -> InputRules.email("broken"));
    }
    @Test void boundsPasswordsByUtf8Bytes() {
        assertTrue(InputRules.validPassword("a".repeat(72)));
        assertFalse(InputRules.validPassword("a".repeat(73)));
        assertFalse(InputRules.validPassword("é".repeat(37)));
        assertFalse(InputRules.validPassword(null));
        assertFalse(InputRules.validPassword("short"));
    }
    @Test void validatesOptionalAndRequiredFields() {
        assertEquals("Food", InputRules.required(" Food ", "Category", 10));
        assertEquals("", InputRules.optional(null, "Description", 2));
        assertThrows(IllegalArgumentException.class, () -> InputRules.required(" ", "Name", 10));
        assertThrows(IllegalArgumentException.class, () -> InputRules.optional("long", "Name", 2));
    }
}
