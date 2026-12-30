package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.model.HelpRequest;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.HelpRequestRepository;
import com.helphub.service.NgoNotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HelpRequestCreationTest {
    private final HelpRequestRepository requests=mock(HelpRequestRepository.class);
    private final AppUserRepository users=mock(AppUserRepository.class);
    private final NgoNotificationService notifications=mock(NgoNotificationService.class);
    private final HelpRequestController controller=new HelpRequestController(requests,users,notifications);

    private void actor(String role) {
        AppUser user=new AppUser();user.setEmail("user@example.test");user.setRole(role);user.setFullName("Community Member");
        when(users.findByEmail("user@example.test")).thenReturn(Optional.of(user));
    }

    @Test void ignoresClientSuppliedOwnershipAndAssignedStatus() {
        actor("USER");
        when(requests.save(any(HelpRequest.class))).thenAnswer(invocation->invocation.getArgument(0));
        HelpRequest submitted=new HelpRequest();
        submitted.setCategory(" Food ");submitted.setDescription("Need help");submitted.setLocation("Guntur");
        submitted.setRequesterName("Impersonator");submitted.setRequesterEmail("other@example.test");
        submitted.setManagedByNgoEmail("ngo@example.test");submitted.setAssignedVolunteerEmail("vol@example.test");submitted.setStatus("COMPLETED");
        HelpRequest saved=controller.add(submitted,()->"user@example.test");
        assertNotSame(submitted,saved);
        assertEquals("Community Member",saved.getRequesterName());
        assertEquals("user@example.test",saved.getRequesterEmail());
        assertEquals("PENDING",saved.getStatus());
        assertNull(saved.getAssignedVolunteerEmail());
        assertNull(saved.getManagedByNgoEmail());
        verify(notifications).notifyAllNgos(anyString(),anyString());
    }
    @Test void storesPriorityAndRejectsInvalidValues() {
        actor("USER");
        when(requests.save(any(HelpRequest.class))).thenAnswer(invocation->invocation.getArgument(0));
        HelpRequest submitted=new HelpRequest();
        submitted.setCategory("Food");submitted.setDescription("Need help");submitted.setLocation("Guntur");
        submitted.setPriority(" high ");
        assertEquals("HIGH",controller.add(submitted,()->"user@example.test").getPriority());
        submitted.setPriority("UNKNOWN");
        assertEquals(400,assertThrows(ResponseStatusException.class,
            ()->controller.add(submitted,()->"user@example.test")).getStatusCode().value());
        verify(requests,times(1)).save(any(HelpRequest.class));
    }

    @Test void malformedNonUserRequestIsRejectedBeforePersistence() {
        actor("NGO");
        HelpRequest submitted=new HelpRequest();
        assertEquals(403,assertThrows(ResponseStatusException.class,
                ()->controller.add(submitted,()->"user@example.test")).getStatusCode().value());
        verifyNoInteractions(requests,notifications);
    }
}


