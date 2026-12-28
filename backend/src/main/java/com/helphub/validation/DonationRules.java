package com.helphub.validation;

import java.math.BigDecimal;
import java.util.Set;

public final class DonationRules {
    private static final Set<String> TYPES = Set.of("Food", "Clothes", "Money", "Medical supplies", "Books");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("999999999.99");
    private DonationRules() {}

    public static String type(String value) {
        String cleaned=InputRules.clean(value);
        if (!TYPES.contains(cleaned)) throw new IllegalArgumentException("Choose a supported donation type.");
        return cleaned;
    }

    public static boolean validMoney(BigDecimal amount) {
        return amount != null && amount.signum() > 0 && amount.compareTo(MAX_AMOUNT) <= 0
                && amount.stripTrailingZeros().scale() <= 2;
    }

    public static String details(String value) {
        return InputRules.required(value,"Donation details",255);
    }
}
