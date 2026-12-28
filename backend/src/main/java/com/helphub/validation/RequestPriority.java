package com.helphub.validation;

import java.util.Locale;
import java.util.Set;

public final class RequestPriority {
    private static final Set<String> VALUES = Set.of("LOW", "MEDIUM", "HIGH");
    private RequestPriority() {}

    public static String normalize(String priority) {
        if (priority == null || priority.isBlank()) return "MEDIUM";
        String normalized = priority.strip().toUpperCase(Locale.ROOT);
        if (!VALUES.contains(normalized)) {
            throw new IllegalArgumentException("Choose Low, Medium or High priority.");
        }
        return normalized;
    }
}
