package com.helphub.validation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VolunteerTaskInputTest {
    @Test void trimsDataAndSupportsUnassignedTasks() {
        var result=VolunteerTaskInput.from(" Food drive ",null," Guntur ",null);
        assertEquals("Food drive",result.title());
        assertEquals("Guntur",result.location());
        assertEquals("",result.description());
        assertEquals("",result.volunteerName());
    }
    @Test void checksRequiredFieldsAndDescriptionLimit() {
        assertThrows(IllegalArgumentException.class,()->VolunteerTaskInput.from("",null,"Guntur",null));
        assertThrows(IllegalArgumentException.class,()->VolunteerTaskInput.from("Task","x".repeat(2001),"Guntur",null));
        assertThrows(IllegalArgumentException.class,()->VolunteerTaskInput.from("Task",null,null,null));
    }
}
