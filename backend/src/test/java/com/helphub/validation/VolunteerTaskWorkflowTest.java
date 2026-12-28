package com.helphub.validation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VolunteerTaskWorkflowTest {
    @Test void adminWorkflowStartsThenCompletesUnassignedTasks() {
        assertTrue(VolunteerTaskWorkflow.administratorTransition("AVAILABLE","IN_PROGRESS"));
        assertTrue(VolunteerTaskWorkflow.administratorTransition("IN_PROGRESS","COMPLETED"));
        assertFalse(VolunteerTaskWorkflow.administratorTransition("AVAILABLE","COMPLETED"));
        assertFalse(VolunteerTaskWorkflow.administratorTransition("COMPLETED","AVAILABLE"));
        assertFalse(VolunteerTaskWorkflow.administratorTransition("ASSIGNED","IN_PROGRESS"));
    }
    @Test void unknownStatusIsRejected() {
        assertFalse(VolunteerTaskWorkflow.supported("UNKNOWN"));
        assertFalse(VolunteerTaskWorkflow.supported(null));
        assertTrue(VolunteerTaskWorkflow.supported("ASSIGNED"));
    }
}
