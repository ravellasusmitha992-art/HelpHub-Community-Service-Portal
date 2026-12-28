package com.helphub.validation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HelpRequestWorkflowTest {
    @Test void onlyRecognizesDocumentedStatuses() {
        assertTrue(HelpRequestWorkflow.supported("PENDING"));
        assertTrue(HelpRequestWorkflow.supported("COMPLETED"));
        assertFalse(HelpRequestWorkflow.supported("UNKNOWN"));
        assertFalse(HelpRequestWorkflow.supported(null));
    }
    @Test void ngoTransitionsCannotSkipOrReverseStates() {
        assertTrue(HelpRequestWorkflow.ngoTransition("PENDING","APPROVED"));
        assertTrue(HelpRequestWorkflow.ngoTransition("PENDING","REJECTED"));
        assertTrue(HelpRequestWorkflow.ngoTransition("APPROVED","COMPLETED"));
        assertFalse(HelpRequestWorkflow.ngoTransition("PENDING","COMPLETED"));
        assertFalse(HelpRequestWorkflow.ngoTransition("COMPLETED","APPROVED"));
    }
}
