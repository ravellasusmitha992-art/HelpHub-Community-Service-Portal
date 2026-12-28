package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.model.VolunteerTask;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.VolunteerTaskRepository;
import com.helphub.service.NgoNotificationService;
import com.helphub.service.VolunteerCertificateGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VolunteerTaskStatusSecurityTest {
    private final AppUserRepository users=mock(AppUserRepository.class);
    private final VolunteerTaskRepository tasks=mock(VolunteerTaskRepository.class);
    private final VolunteerTaskController controller=new VolunteerTaskController(tasks,users,
            mock(VolunteerCertificateGenerator.class),mock(NgoNotificationService.class));

    private void actor(String role) {
        AppUser actor=new AppUser();actor.setRole(role);actor.setEmail("actor@example.test");
        when(users.findByEmail("actor@example.test")).thenReturn(Optional.of(actor));
    }
    @Test void unrelatedRolesCannotUpdateAnyTask() {
        for(String role:java.util.List.of("USER","DONOR","NGO","SUPPORT")){
            actor(role);
            assertEquals(403,assertThrows(ResponseStatusException.class,
                    ()->controller.status(8L,"COMPLETED",()->"actor@example.test")).getStatusCode().value());
        }
        verifyNoInteractions(tasks);
    }
    @Test void adminCannotCompleteAnAssignedVolunteersTask() {
        actor("ADMIN");
        VolunteerTask task=new VolunteerTask();task.setVolunteerEmail("vol@example.test");task.setStatus("IN_PROGRESS");
        when(tasks.findLockedById(8L)).thenReturn(Optional.of(task));
        assertEquals(403,assertThrows(ResponseStatusException.class,
                ()->controller.status(8L,"COMPLETED",()->"actor@example.test")).getStatusCode().value());
        verify(tasks,never()).save(any(VolunteerTask.class));
    }
    @Test void adminCanAdvanceOnlyUnassignedTasksInOrder() {
        actor("ADMIN");
        VolunteerTask task=new VolunteerTask();
        when(tasks.findLockedById(8L)).thenReturn(Optional.of(task));
        when(tasks.save(task)).thenReturn(task);
        assertEquals(409,assertThrows(ResponseStatusException.class,
                ()->controller.status(8L,"COMPLETED",()->"actor@example.test")).getStatusCode().value());
        assertEquals("IN_PROGRESS",controller.status(8L,"IN_PROGRESS",()->"actor@example.test").getStatus());
        assertEquals("COMPLETED",controller.status(8L,"COMPLETED",()->"actor@example.test").getStatus());
        assertNull(task.getServiceHours());
    }
}
