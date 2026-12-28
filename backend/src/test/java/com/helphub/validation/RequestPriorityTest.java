package com.helphub.validation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RequestPriorityTest {
    @Test void defaultsAndNormalizesPriorities() {
        assertEquals("MEDIUM",RequestPriority.normalize(null));
        assertEquals("MEDIUM",RequestPriority.normalize(" "));
        assertEquals("HIGH",RequestPriority.normalize(" high "));
        assertEquals("LOW",RequestPriority.normalize("LOW"));
    }
    @Test void rejectsUnrecognizedPriority() {
        assertThrows(IllegalArgumentException.class,()->RequestPriority.normalize("URGENT"));
    }
}
