package com.helphub.validation;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class InputRules {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Set<String> PUBLIC_ROLES = Set.of("USER", "VOLUNTEER", "DONOR", "NGO");

    private InputRules() {}

    public static String clean(String value) {
        return value == null ? "" : value.strip();
    }

    public static String required(String value, String label, int maximum) {
        String cleaned = clean(value);
        if (cleaned.isEmpty() || cleaned.length() > maximum) {
            throw new IllegalArgumentException(label + " is required and must be at most " + maximum + " characters.");
        }
        return cleaned;
    }

    public static String optional(String value, String label, int maximum) {
        String cleaned = clean(value);
        if (cleaned.length() > maximum) {
            throw new IllegalArgumentException(label + " must be at most " + maximum + " characters.");
        }
        return cleaned;
    }

    public static String email(String value) {
        String normalized = clean(value).toLowerCase(Locale.ROOT);
        if (normalized.length() > 254 || !EMAIL.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        return normalized;
    }

    public static boolean validPassword(String value) {
        return value != null && value.length() >= 8
                && value.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    public static boolean validLoginPassword(String value) {
        return value != null && !value.isEmpty() && value.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    public static String publicRole(String value) {
        String normalized = value == null ? "USER" : clean(value).toUpperCase(Locale.ROOT);
        if (!PUBLIC_ROLES.contains(normalized)) {
            throw new IllegalArgumentException("Admin and Support accounts must be provisioned by an administrator.");
        }
        return normalized;
    }
}
