package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.model.HelpRequest;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.HelpRequestRepository;
import com.helphub.service.NgoNotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HelpRequestControllerTest {

    private static final String NGO_EMAIL = "ngo@example.test";
    private static final String USER_EMAIL = "user@example.test";

    @Mock
    private HelpRequestRepository requests;
    @Mock
    private AppUserRepository users;
    @Mock
    private NgoNotificationService ngoNotifications;
    @InjectMocks
    private HelpRequestController controller;

    @Test
    void ngoCanApproveOrRejectPendingRequests() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));
        HelpRequest approvedRequest = request("PENDING", null);
        HelpRequest rejectedRequest = request("PENDING", null);
        when(requests.findLockedById(1L)).thenReturn(Optional.of(approvedRequest));
        when(requests.findLockedById(2L)).thenReturn(Optional.of(rejectedRequest));
        when(requests.save(any(HelpRequest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals("APPROVED",
                controller.status(1L, "APPROVED", principal(NGO_EMAIL)).getStatus());
        assertEquals(NGO_EMAIL, approvedRequest.getManagedByNgoEmail());
        assertEquals("REJECTED",
                controller.status(2L, "REJECTED", principal(NGO_EMAIL)).getStatus());
    }

    @Test
    void ngoCannotUpdateAnotherNgosRequestOrSkipStatusTransition() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));
        when(requests.findLockedById(3L))
                .thenReturn(Optional.of(request("PENDING", "other-ngo@example.test")));
        when(requests.findLockedById(4L)).thenReturn(Optional.of(request("PENDING", null)));

        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.status(3L, "APPROVED", principal(NGO_EMAIL)))
                .getStatusCode().value());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.status(4L, "COMPLETED", principal(NGO_EMAIL)))
                .getStatusCode().value());
    }

    @Test
    void userCanReadOnlyOwnRequests() {
        when(users.findByEmail(USER_EMAIL)).thenReturn(Optional.of(account(USER_EMAIL, "USER")));
        List<HelpRequest> ownRequests = List.of(request("PENDING", null));
        when(requests.findByRequesterEmail(USER_EMAIL)).thenReturn(ownRequests);

        assertEquals(ownRequests, controller.all(principal(USER_EMAIL)));
        verify(requests, never()).findAll();
    }

    private AppUser account(String email, String role) {
        AppUser user = new AppUser();
        user.setEmail(email);
        user.setRole(role);
        return user;
    }

    private HelpRequest request(String status, String manager) {
        HelpRequest request = new HelpRequest();
        request.setStatus(status);
        request.setManagedByNgoEmail(manager);
        return request;
    }

    private Principal principal(String email) {
        return () -> email;
    }
}
