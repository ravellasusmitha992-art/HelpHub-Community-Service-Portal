
package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.model.VolunteerTask;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.VolunteerTaskRepository;
import com.helphub.service.NgoNotificationService;
import com.helphub.service.VolunteerCertificateGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VolunteerTaskControllerTest {

    private static final String VOLUNTEER_EMAIL = "volunteer@example.test";

    @Mock
    private VolunteerTaskRepository tasks;

    @Mock
    private AppUserRepository users;

    @Mock
    private VolunteerCertificateGenerator certificates;

    @Mock
    private NgoNotificationService ngoNotifications;

    @InjectMocks
    private VolunteerTaskController controller;

    private AppUser volunteer;

    @BeforeEach
    void setUp() {
        volunteer = new AppUser();
        volunteer.setFullName("Test Volunteer");
        volunteer.setEmail(VOLUNTEER_EMAIL);
        volunteer.setRole("VOLUNTEER");
        lenient().when(users.findByEmail(VOLUNTEER_EMAIL))
                .thenReturn(Optional.of(volunteer));
        lenient().when(users.findByFullNameAndRole("Test Volunteer", "VOLUNTEER"))
                .thenReturn(List.of(volunteer));
        lenient().when(tasks.findByVolunteerNameAndVolunteerEmailIsNull("Test Volunteer"))
                .thenReturn(List.of());
    }

    @Test
    void volunteerTaskListIncludesOnlyAvailableAndOwnedTasks() {
        VolunteerTask available = task("AVAILABLE", null);
        VolunteerTask mine = task("ASSIGNED", VOLUNTEER_EMAIL);
        when(tasks.findByStatusAndVolunteerEmailIsNull("AVAILABLE"))
                .thenReturn(List.of(available));
        when(tasks.findByVolunteerEmail(VOLUNTEER_EMAIL)).thenReturn(List.of(mine));

        List<VolunteerTask> result = controller.all(principal(VOLUNTEER_EMAIL));

        assertEquals(List.of(available, mine), result);
    }

    @Test
    void nonVolunteerTaskListRemainsUnfiltered() {
        AppUser admin = new AppUser();
        admin.setEmail("admin@example.test");
        admin.setRole("ADMIN");
        when(users.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));
        List<VolunteerTask> allTasks = List.of(
                task("AVAILABLE", null),
                task("ASSIGNED", VOLUNTEER_EMAIL));
        when(tasks.findAll()).thenReturn(allTasks);

        assertEquals(allTasks, controller.all(principal(admin.getEmail())));
    }

    @Test
    void volunteerCanAcceptOnlyAnAvailableTask() {
        VolunteerTask available = task("AVAILABLE", null);
        when(tasks.findLockedById(4L)).thenReturn(Optional.of(available));
        when(users.findLockedByEmailAndRole(VOLUNTEER_EMAIL, "VOLUNTEER"))
                .thenReturn(Optional.of(volunteer));
        when(tasks.save(available)).thenReturn(available);

        VolunteerTask accepted = controller.accept(4L, principal(VOLUNTEER_EMAIL));

        assertEquals("ASSIGNED", accepted.getStatus());
        assertEquals(VOLUNTEER_EMAIL, accepted.getVolunteerEmail());
        assertNotNull(accepted.getAssignedAt());
        assertThrows(ResponseStatusException.class,
                () -> controller.accept(4L, principal(VOLUNTEER_EMAIL)));
    }

    @Test
    void volunteerWithActiveWorkCannotAcceptAnotherTask() {
        VolunteerTask available = task("AVAILABLE", null);
        when(tasks.findLockedById(8L)).thenReturn(Optional.of(available));
        when(users.findLockedByEmailAndRole(VOLUNTEER_EMAIL, "VOLUNTEER"))
                .thenReturn(Optional.of(volunteer));
        when(tasks.existsByVolunteerEmailAndStatusIn(
                VOLUNTEER_EMAIL, List.of("ASSIGNED", "IN_PROGRESS"))).thenReturn(true);

        var error = assertThrows(ResponseStatusException.class,
                () -> controller.accept(8L, principal(VOLUNTEER_EMAIL)));

        assertEquals(409, error.getStatusCode().value());
        assertNull(available.getVolunteerEmail());
        verify(tasks, never()).save(any());
    }

    @Test
    void nonVolunteerCannotAcceptATask() {
        AppUser user = new AppUser();
        user.setEmail("user@example.test");
        user.setRole("USER");
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> controller.accept(7L, principal(user.getEmail())));

        assertEquals(403, error.getStatusCode().value());
        verify(tasks, never()).findLockedById(7L);
    }

    @Test
    void volunteerCanOnlyCompleteOwnedTasksThroughValidTransitions() {
        VolunteerTask assigned = task("ASSIGNED", VOLUNTEER_EMAIL);
        when(tasks.findLockedById(5L)).thenReturn(Optional.of(assigned));
        when(tasks.save(assigned)).thenReturn(assigned);

        VolunteerTask inProgress = controller.status(
                5L, "IN_PROGRESS", principal(VOLUNTEER_EMAIL));
        assertEquals("IN_PROGRESS", inProgress.getStatus());
        assertNotNull(inProgress.getStartedAt());

        assigned.setStartedAt(Instant.now().minusSeconds(7200));
        VolunteerTask completed = controller.status(
                5L, "COMPLETED", principal(VOLUNTEER_EMAIL));
        assertEquals("COMPLETED", completed.getStatus());
        assertNotNull(completed.getCompletedAt());
        assertTrue(completed.getServiceHours() >= 1.99);

        ResponseStatusException invalidTransition = assertThrows(
                ResponseStatusException.class,
                () -> controller.status(5L, "ASSIGNED", principal(VOLUNTEER_EMAIL)));
        assertEquals(409, invalidTransition.getStatusCode().value());
    }

    @Test
    void volunteerCannotUpdateAnotherVolunteersTask() {
        VolunteerTask otherTask = task("ASSIGNED", "other@example.test");
        when(tasks.findLockedById(6L)).thenReturn(Optional.of(otherTask));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> controller.status(6L, "IN_PROGRESS", principal(VOLUNTEER_EMAIL)));

        assertEquals(403, error.getStatusCode().value());
        verify(tasks, never()).save(otherTask);
    }

    @Test
    void ngoCanViewAvailableAndOwnAssignedTasks() {
        String ngoEmail = "ngo@example.test";
        AppUser ngo = new AppUser();
        ngo.setEmail(ngoEmail);
        ngo.setRole("NGO");

        VolunteerTask available = task("AVAILABLE", null);
        VolunteerTask assigned = task("ASSIGNED", VOLUNTEER_EMAIL);
        assigned.setAssignedNgoEmail(ngoEmail);

        when(users.findByEmail(ngoEmail)).thenReturn(Optional.of(ngo));
        when(tasks.findByStatusAndVolunteerEmailIsNullAndAssignedNgoEmailIsNull("AVAILABLE"))
                .thenReturn(List.of(available));
        when(tasks.findByAssignedNgoEmail(ngoEmail)).thenReturn(List.of(assigned));

        List<VolunteerTask> result = controller.all(principal(ngoEmail));

        assertEquals(List.of(available, assigned), result);
        verify(tasks).findByAssignedNgoEmail(ngoEmail);
        verify(tasks, never()).findAll();
    }

    @Test
    void regularUserCannotViewVolunteerTaskRecords() {
        String email = "user@example.test";
        AppUser user = new AppUser();
        user.setEmail(email);
        user.setRole("USER");

        when(users.findByEmail(email)).thenReturn(Optional.of(user));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> controller.all(principal(email)));

        assertEquals(403, error.getStatusCode().value());
        verify(tasks, never()).findAll();
    }

    @Test
    void volunteerCannotCompleteTaskWithoutStartTime() {
        VolunteerTask assigned = task("IN_PROGRESS", VOLUNTEER_EMAIL);
        assigned.setStartedAt(null);
        when(tasks.findLockedById(20L)).thenReturn(Optional.of(assigned));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> controller.status(20L, "COMPLETED", principal(VOLUNTEER_EMAIL)));

        assertEquals(409, error.getStatusCode().value());
        verify(tasks, never()).save(any());
    }

    @Test
    void volunteerCanDownloadCertificateForCompletedTask() {
        VolunteerTask completed = task("COMPLETED", VOLUNTEER_EMAIL);
        completed.setStartedAt(Instant.now().minusSeconds(7200));
        completed.setCompletedAt(Instant.now());

        byte[] pdf = new byte[]{1, 2, 3};

        when(tasks.findById(21L)).thenReturn(Optional.of(completed));
        when(certificates.generate(volunteer.getFullName(), completed)).thenReturn(pdf);

        var response = controller.certificate(21L, principal(VOLUNTEER_EMAIL));

        assertEquals(200, response.getStatusCode().value());
        assertArrayEquals(pdf, response.getBody());
        assertEquals("application/pdf", response.getHeaders().getContentType().toString());
        verify(certificates).generate(volunteer.getFullName(), completed);
    }

    @Test
    void certificateIsUnavailableForIncompleteTask() {
        VolunteerTask incomplete = task("IN_PROGRESS", VOLUNTEER_EMAIL);
        incomplete.setStartedAt(Instant.now());

        when(tasks.findById(22L)).thenReturn(Optional.of(incomplete));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> controller.certificate(22L, principal(VOLUNTEER_EMAIL)));

        assertEquals(409, error.getStatusCode().value());
        verify(certificates, never()).generate(anyString(), any());
    }

    private VolunteerTask task(String status, String owner) {
        VolunteerTask task = new VolunteerTask();
        task.setTitle("Community task");
        task.setStatus(status);
        task.setVolunteerEmail(owner);
        return task;
    }

    private Principal principal(String email) {
        return () -> email;
    }

    @Test
    void adminCanCreateAvailableTask() {
        AppUser admin = new AppUser();
        admin.setEmail("admin@example.test");
        admin.setRole("ADMIN");
        when(users.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));

        when(tasks.save(any(VolunteerTask.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        VolunteerTask input = task("AVAILABLE", null);
        input.setTitle("Food distribution");
        input.setDescription("Distribute food");
        input.setLocation("Hyderabad");

        VolunteerTask result = controller.add(input, principal(admin.getEmail()));

        assertEquals("Food distribution", result.getTitle());
        assertEquals("AVAILABLE", result.getStatus());
        verify(tasks).save(any(VolunteerTask.class));
    }

    @Test
    void nonAdminCannotCreateTask() {
        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> controller.add(task("AVAILABLE", null),
                        principal(VOLUNTEER_EMAIL)));

        assertEquals(403, error.getStatusCode().value());
        verify(tasks, never()).save(any());
    }

    @Test
    void adminCannotCreateTaskWithInvalidDetails() {
        AppUser admin = new AppUser();
        admin.setEmail("admin@example.test");
        admin.setRole("ADMIN");
        when(users.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));

        VolunteerTask invalid = task("AVAILABLE", null);
        invalid.setTitle(" ");

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> controller.add(invalid, principal(admin.getEmail())));

        assertEquals(400, error.getStatusCode().value());
        verify(tasks, never()).save(any());
    }

    @Test
    void adminCannotCreateTaskWithNullInput() {
        AppUser admin = new AppUser();
        admin.setEmail("admin@example.test");
        admin.setRole("ADMIN");
        when(users.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> controller.add(null, principal(admin.getEmail())));

        assertEquals(400, error.getStatusCode().value());
        verify(tasks, never()).save(any());
    }

    @Test
    void unsupportedTaskStatusIsRejected() {
        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> controller.status(
                        30L, "UNKNOWN", principal(VOLUNTEER_EMAIL)));

        assertEquals(400, error.getStatusCode().value());
        verify(tasks, never()).findLockedById(anyLong());
    }

    @Test
    void missingTaskCannotBeUpdated() {
        when(tasks.findLockedById(31L)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> controller.status(
                        31L, "IN_PROGRESS", principal(VOLUNTEER_EMAIL)));

        assertEquals(404, error.getStatusCode().value());
        verify(tasks, never()).save(any());
    }
@Test
void adminCanMoveAvailableTaskToInProgress() {
    AppUser admin = new AppUser();
    admin.setEmail("admin@example.test");
    admin.setRole("ADMIN");
    when(users.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));

    VolunteerTask task = task("AVAILABLE", null);
    when(tasks.findLockedById(40L)).thenReturn(Optional.of(task));
    when(tasks.save(any())).thenAnswer(inv -> inv.getArgument(0));

    VolunteerTask result = controller.status(
            40L, "IN_PROGRESS", principal(admin.getEmail()));

    assertEquals("IN_PROGRESS", result.getStatus());
    verify(tasks).save(task);
}

@Test
void adminCannotUpdateVolunteerAssignedTask() {
    AppUser admin = new AppUser();
    admin.setEmail("admin@example.test");
    admin.setRole("ADMIN");
    when(users.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));

    VolunteerTask task = task("ASSIGNED", VOLUNTEER_EMAIL);
    when(tasks.findLockedById(41L)).thenReturn(Optional.of(task));

    ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> controller.status(41L, "COMPLETED", principal(admin.getEmail())));

    assertEquals(403, error.getStatusCode().value());
    verify(tasks, never()).save(any());
}

@Test
void volunteerCannotSkipTaskStatusTransition() {
    VolunteerTask task = task("ASSIGNED", VOLUNTEER_EMAIL);
    when(tasks.findLockedById(42L)).thenReturn(Optional.of(task));

    ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> controller.status(42L, "COMPLETED", principal(VOLUNTEER_EMAIL)));

    assertEquals(409, error.getStatusCode().value());
    verify(tasks, never()).save(any());
}

@Test
void volunteerCannotUpdateTaskWithInvalidOwnership() {
    VolunteerTask task = task("ASSIGNED", "other@example.test");
    when(tasks.findLockedById(43L)).thenReturn(Optional.of(task));

    ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> controller.status(43L, "IN_PROGRESS", principal(VOLUNTEER_EMAIL)));

    assertEquals(403, error.getStatusCode().value());
    verify(tasks, never()).save(any());
}
@Test
void certificateCannotBeDownloadedForAnotherVolunteerTask() {
    VolunteerTask task = task("COMPLETED", "other@example.test");
    when(tasks.findById(50L)).thenReturn(Optional.of(task));

    ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> controller.certificate(50L, principal(VOLUNTEER_EMAIL)));

    assertEquals(404, error.getStatusCode().value());
    verify(certificates, never()).generate(anyString(), any());
}

@Test
void certificateCannotBeDownloadedWhenTaskDoesNotExist() {
    when(tasks.findById(51L)).thenReturn(Optional.empty());

    ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> controller.certificate(51L, principal(VOLUNTEER_EMAIL)));

    assertEquals(404, error.getStatusCode().value());
}

@Test
void nonVolunteerCannotDownloadCertificate() {
    AppUser admin = new AppUser();
    admin.setEmail("admin@example.test");
    admin.setRole("ADMIN");
    when(users.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));

    ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> controller.certificate(52L, principal(admin.getEmail())));

    assertEquals(403, error.getStatusCode().value());
    verify(tasks, never()).findById(anyLong());
}

@Test
void acceptingTaskFailsWhenVolunteerNoLongerExists() {
    VolunteerTask available = task("AVAILABLE", null);
    when(tasks.findLockedById(53L)).thenReturn(Optional.of(available));
    when(users.findLockedByEmailAndRole(VOLUNTEER_EMAIL, "VOLUNTEER"))
            .thenReturn(Optional.empty());

    ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> controller.accept(53L, principal(VOLUNTEER_EMAIL)));

    assertEquals(409, error.getStatusCode().value());
    verify(tasks, never()).save(any());
}

@Test
void adminCannotUpdateNgoAssignedTask() {
    AppUser admin = new AppUser();
    admin.setEmail("admin@example.test");
    admin.setRole("ADMIN");
    when(users.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));

    VolunteerTask task = task("AVAILABLE", null);
    task.setAssignedNgoEmail("ngo@example.test");
    when(tasks.findLockedById(54L)).thenReturn(Optional.of(task));

    ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> controller.status(54L, "IN_PROGRESS", principal(admin.getEmail())));

    assertEquals(403, error.getStatusCode().value());
    verify(tasks, never()).save(any());
}
@Test
void acceptingTaskNotifiesAllNgos() {
    VolunteerTask available = task("AVAILABLE", null);
    

    when(tasks.findLockedById(60L)).thenReturn(Optional.of(available));
    when(users.findLockedByEmailAndRole(VOLUNTEER_EMAIL, "VOLUNTEER"))
            .thenReturn(Optional.of(volunteer));
    when(tasks.save(available)).thenReturn(available);

    controller.accept(60L, principal(VOLUNTEER_EMAIL));

    verify(ngoNotifications).notifyAllNgos(
            eq("Volunteer task update"),
            contains("accepted task #"));
}

@Test
void volunteerStatusUpdateNotifiesAllNgos() {
    VolunteerTask assigned = task("ASSIGNED", VOLUNTEER_EMAIL);
   
    when(tasks.findLockedById(61L)).thenReturn(Optional.of(assigned));
    when(tasks.save(assigned)).thenReturn(assigned);

    controller.status(61L, "IN_PROGRESS", principal(VOLUNTEER_EMAIL));

    verify(ngoNotifications).notifyAllNgos(
            eq("Volunteer task update"),
            contains("now in_progress"));
}

@Test
void volunteerStatusUpdateNotifiesAssignedNgo() {
    VolunteerTask assigned = task("ASSIGNED", VOLUNTEER_EMAIL);
    
    assigned.setAssignedNgoEmail("ngo@example.test");

    when(tasks.findLockedById(62L)).thenReturn(Optional.of(assigned));
    when(tasks.save(assigned)).thenReturn(assigned);

    controller.status(62L, "IN_PROGRESS", principal(VOLUNTEER_EMAIL));

    verify(ngoNotifications).notifyNgo(
            eq("ngo@example.test"),
            eq("Volunteer task update"),
            contains("now in_progress"));
    verify(ngoNotifications, never()).notifyAllNgos(anyString(), anyString());
}

@Test
void adminStatusUpdateDoesNotSendVolunteerNotification() {
    AppUser admin = new AppUser();
    admin.setEmail("admin@example.test");
    admin.setRole("ADMIN");

    VolunteerTask available = task("AVAILABLE", null);
    when(users.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));
    when(tasks.findLockedById(63L)).thenReturn(Optional.of(available));
    when(tasks.save(available)).thenReturn(available);

    controller.status(63L, "IN_PROGRESS", principal(admin.getEmail()));

    verifyNoInteractions(ngoNotifications);
}
}
