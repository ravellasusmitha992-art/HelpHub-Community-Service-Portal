package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.model.VolunteerTask;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.VolunteerTaskRepository;
import com.helphub.service.NgoNotificationService;
import com.helphub.service.VolunteerCertificateGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VolunteerTaskCreationTest {
    private final AppUserRepository users=mock(AppUserRepository.class);
    private final VolunteerTaskRepository tasks=mock(VolunteerTaskRepository.class);
    private final VolunteerTaskController controller=new VolunteerTaskController(tasks,users,
            mock(VolunteerCertificateGenerator.class),mock(NgoNotificationService.class));

    private void admin() {
        AppUser actor=new AppUser();actor.setRole("ADMIN");actor.setEmail("admin@example.test");
        when(users.findByEmail("admin@example.test")).thenReturn(Optional.of(actor));
    }
    private VolunteerTask input() {
        VolunteerTask task=new VolunteerTask();task.setTitle("Food drive");task.setLocation("Guntur");return task;
    }
    @Test void stripsClientControlledAssignmentAndTrackingFields() {
        admin();
        when(tasks.save(any(VolunteerTask.class))).thenAnswer(invocation->invocation.getArgument(0));
        VolunteerTask submitted=input();
        submitted.setVolunteerEmail("vol@example.test");submitted.setAssignedNgoEmail("ngo@example.test");
        submitted.setHelpRequestId(42L);submitted.setCompletedAt(Instant.now());submitted.setStatus("COMPLETED");
        VolunteerTask saved=controller.add(submitted,()->"admin@example.test");
        assertNotSame(submitted,saved);assertEquals("AVAILABLE",saved.getStatus());
        assertNull(saved.getVolunteerEmail());assertNull(saved.getAssignedNgoEmail());
        assertNull(saved.getHelpRequestId());assertNull(saved.getCompletedAt());
    }
    @Test void rejectsUnknownVolunteerNameInsteadOfSavingAmbiguousAssignment() {
        admin();
        VolunteerTask submitted=input();submitted.setVolunteerName("Unknown");
        when(users.findByFullNameAndRole("Unknown","VOLUNTEER")).thenReturn(List.of());
        assertEquals(400,assertThrows(ResponseStatusException.class,
                ()->controller.add(submitted,()->"admin@example.test")).getStatusCode().value());
        verifyNoInteractions(tasks);
    }
}
