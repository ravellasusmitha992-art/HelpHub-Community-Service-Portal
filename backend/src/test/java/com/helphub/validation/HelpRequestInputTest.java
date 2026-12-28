package com.helphub.validation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HelpRequestInputTest {
    @Test void trimsAllRequiredFields() {
        var input=HelpRequestInput.from(" Food "," Need groceries "," Guntur ");
        assertEquals("Food",input.category());
        assertEquals("Need groceries",input.description());
        assertEquals("Guntur",input.location());
    }
    @Test void rejectsMissingAndOverlongValues() {
        assertThrows(IllegalArgumentException.class,()->HelpRequestInput.from("Food",null,"Guntur"));
        assertThrows(IllegalArgumentException.class,()->HelpRequestInput.from("Food","x".repeat(256),"Guntur"));
        assertThrows(IllegalArgumentException.class,()->HelpRequestInput.from("Food","Details"," "));
    }
}
