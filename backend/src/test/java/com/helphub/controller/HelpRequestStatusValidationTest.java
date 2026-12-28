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

class HelpRequestStatusValidationTest {
    private final HelpRequestRepository requests=mock(HelpRequestRepository.class);
    private final AppUserRepository users=mock(AppUserRepository.class);
    private final HelpRequestController controller=new HelpRequestController(requests,users,mock(NgoNotificationService.class));

    private void role(String role) {
        AppUser actor=new AppUser();actor.setEmail("actor@example.test");actor.setRole(role);
        when(users.findByEmail("actor@example.test")).thenReturn(Optional.of(actor));
    }
    @Test void rejectsUnknownStatusBeforeFetchingRecord() {
        role("ADMIN");
        assertEquals(400,assertThrows(ResponseStatusException.class,
                ()->controller.status(1L,"TYPO",()->"actor@example.test")).getStatusCode().value());
        verifyNoInteractions(requests);
    }
    @Test void adminWritesThroughLockedRecordAndUsersCannotMutate() {
        role("ADMIN");
        HelpRequest request=new HelpRequest();
        when(requests.findLockedById(1L)).thenReturn(Optional.of(request));
        when(requests.save(request)).thenReturn(request);
        assertEquals("APPROVED",controller.status(1L,"APPROVED",()->"actor@example.test").getStatus());
        verify(requests).findLockedById(1L);
        role("USER");
        assertEquals(403,assertThrows(ResponseStatusException.class,
                ()->controller.status(1L,"REJECTED",()->"actor@example.test")).getStatusCode().value());
    }
}
