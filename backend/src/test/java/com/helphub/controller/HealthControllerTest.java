
package com.helphub.controller;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HealthControllerTest {

    private final HealthController controller = new HealthController();

    @Test
    void healthReturnsUpStatus() {
        Map<String, String> result = controller.health();

        assertEquals(Map.of("status", "UP"), result);
    }
}
