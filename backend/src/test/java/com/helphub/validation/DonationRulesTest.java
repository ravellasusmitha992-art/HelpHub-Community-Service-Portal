package com.helphub.validation;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DonationRulesTest {
    @Test void handlesExactAmountsAndBoundaries() {
        assertTrue(DonationRules.validMoney(new BigDecimal("25.50")));
        assertTrue(DonationRules.validMoney(new BigDecimal("999999999.99")));
        assertTrue(DonationRules.validMoney(new BigDecimal("10.000")));
        for(String value:new String[]{"0","-1","1.001","1000000000","1E+1000"}){
            assertFalse(DonationRules.validMoney(new BigDecimal(value)),value);
        }
        assertFalse(DonationRules.validMoney(null));
    }
    @Test void rejectsUnsupportedTypesAndOversizeDetails() {
        assertEquals("Food",DonationRules.type(" Food "));
        assertThrows(IllegalArgumentException.class,()->DonationRules.type("Unknown"));
        assertThrows(IllegalArgumentException.class,()->DonationRules.details("x".repeat(256)));
    }
}
