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

class HelpRequestCancellationTest {
    private final HelpRequestRepository requests=mock(HelpRequestRepository.class);
    private final AppUserRepository users=mock(AppUserRepository.class);
    private final HelpRequestController controller=new HelpRequestController(requests,users,mock(NgoNotificationService.class));
    private void actor(String role) {
        AppUser user=new AppUser();user.setEmail("user@example.test");user.setRole(role);
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
    }
    @Test void ownerCanCancelAnUnassignedPendingRequest() {
        actor("USER");
        HelpRequest request=new HelpRequest();request.setRequesterEmail("user@example.test");
        when(requests.findLockedById(1L)).thenReturn(Optional.of(request));
        when(requests.save(request)).thenReturn(request);
        assertEquals("CANCELLED",controller.cancel(1L,()->"user@example.test").getStatus());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->controller.cancel(1L,()->"user@example.test")).getStatusCode().value());
        verify(requests,times(1)).save(request);
    }
    @Test void otherOwnersAndAssignedRequestsCannotBeCancelled() {
        actor("USER");
        HelpRequest request=new HelpRequest();request.setRequesterEmail("other@example.test");
        when(requests.findLockedById(2L)).thenReturn(Optional.of(request));
        assertEquals(404,assertThrows(ResponseStatusException.class,()->controller.cancel(2L,()->"user@example.test")).getStatusCode().value());
        request.setRequesterEmail("user@example.test");request.setManagedByNgoEmail("ngo@example.test");
        assertEquals(409,assertThrows(ResponseStatusException.class,()->controller.cancel(2L,()->"user@example.test")).getStatusCode().value());
        verify(requests,never()).save(any(HelpRequest.class));
    }
    @Test void adminCannotReopenCancelledRequest() {
        actor("ADMIN");HelpRequest request=new HelpRequest();request.setStatus("CANCELLED");
        when(requests.findLockedById(3L)).thenReturn(Optional.of(request));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->controller.status(3L,"APPROVED",()->"user@example.test")).getStatusCode().value());
    }
}
