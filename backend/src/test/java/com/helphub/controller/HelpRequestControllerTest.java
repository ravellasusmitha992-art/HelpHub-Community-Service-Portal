
package com.helphub.controller;

import com.helphub.dto.HelpRequestUpdate;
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
    private static final String VOLUNTEER_EMAIL = "volunteer@example.test";

    @Mock private HelpRequestRepository requests;
    @Mock private AppUserRepository users;
    @Mock private NgoNotificationService ngoNotifications;

    @InjectMocks private HelpRequestController controller;

    @Test
    void ngoCanApproveOrRejectPendingRequests() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));
        HelpRequest approved = request("PENDING", null);
        HelpRequest rejected = request("PENDING", null);
        when(requests.findLockedById(1L)).thenReturn(Optional.of(approved));
        when(requests.findLockedById(2L)).thenReturn(Optional.of(rejected));
        when(requests.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertEquals("APPROVED", controller.status(1L, "APPROVED", principal(NGO_EMAIL)).getStatus());
        assertEquals(NGO_EMAIL, approved.getManagedByNgoEmail());
        assertEquals("REJECTED", controller.status(2L, "REJECTED", principal(NGO_EMAIL)).getStatus());
    }

    @Test
    void ngoCannotUpdateAnotherNgosRequestOrSkipStatusTransition() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));
        when(requests.findLockedById(3L)).thenReturn(Optional.of(request("PENDING", "other-ngo@example.test")));
        when(requests.findLockedById(4L)).thenReturn(Optional.of(request("PENDING", null)));

        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.status(3L, "APPROVED", principal(NGO_EMAIL))).getStatusCode().value());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.status(4L, "COMPLETED", principal(NGO_EMAIL))).getStatusCode().value());
    }

    @Test
    void userCanReadOnlyOwnRequests() {
        when(users.findByEmail(USER_EMAIL)).thenReturn(Optional.of(account(USER_EMAIL, "USER")));
        List<HelpRequest> own = List.of(request("PENDING", null));
        when(requests.findByRequesterEmail(USER_EMAIL)).thenReturn(own);
        assertEquals(own, controller.all(principal(USER_EMAIL)));
        verify(requests, never()).findAll();
    }

    @Test
    void ngoCanViewPublicRequestsAndOwnManagedRequests() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));
        List<HelpRequest> pending = List.of(request("PENDING", null));
        List<HelpRequest> approved = List.of(request("APPROVED", null));
        List<HelpRequest> managed = List.of(request("COMPLETED", NGO_EMAIL));
        when(requests.findByStatusAndManagedByNgoEmailIsNull("PENDING")).thenReturn(pending);
        when(requests.findByStatusAndManagedByNgoEmailIsNull("APPROVED")).thenReturn(approved);
        when(requests.findByManagedByNgoEmail(NGO_EMAIL)).thenReturn(managed);

        List<HelpRequest> result = controller.all(principal(NGO_EMAIL));
        assertEquals(3, result.size());
        assertTrue(result.containsAll(pending));
        assertTrue(result.containsAll(approved));
        assertTrue(result.containsAll(managed));
    }

    @Test
    void adminCanViewAllHelpRequests() {
        String email = "admin@example.test";
        when(users.findByEmail(email)).thenReturn(Optional.of(account(email, "ADMIN")));
        List<HelpRequest> all = List.of(request("PENDING", null));
        when(requests.findAll()).thenReturn(all);
        assertEquals(all, controller.all(principal(email)));
    }

    @Test
    void volunteerCannotViewHelpRequestRecords() {
        when(users.findByEmail(VOLUNTEER_EMAIL)).thenReturn(Optional.of(account(VOLUNTEER_EMAIL, "VOLUNTEER")));
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.all(principal(VOLUNTEER_EMAIL))).getStatusCode().value());
        verifyNoInteractions(requests);
    }

    @Test
    void missingUserCannotViewHelpRequests() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.empty());
        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> controller.all(principal(NGO_EMAIL))).getStatusCode().value());
        verifyNoInteractions(requests);
    }

    @Test
    void userCanCreateHelpRequest() {
        when(users.findByEmail(USER_EMAIL)).thenReturn(Optional.of(account(USER_EMAIL, "USER")));
        when(requests.save(any())).thenAnswer(inv -> inv.getArgument(0));
        HelpRequest input = new HelpRequest();
        input.setCategory("Food");
        input.setDescription("Need food support");
        input.setLocation("Hyderabad");

        HelpRequest result = controller.add(input, principal(USER_EMAIL));
        assertEquals("PENDING", result.getStatus());
        assertEquals(USER_EMAIL, result.getRequesterEmail());
        verify(ngoNotifications).notifyAllNgos(anyString(), anyString());
    }

    @Test
    void nonUserCannotCreateRequest() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.add(new HelpRequest(), principal(NGO_EMAIL))).getStatusCode().value());
    }

    @Test
    void userCannotEditAnotherUsersRequest() {
        when(users.findByEmail(USER_EMAIL)).thenReturn(Optional.of(account(USER_EMAIL, "USER")));
        HelpRequest existing = request("PENDING", null);
        existing.setRequesterEmail("another@example.test");
        when(requests.findLockedById(10L)).thenReturn(Optional.of(existing));

        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> controller.update(10L, mock(HelpRequestUpdate.class), principal(USER_EMAIL)))
                .getStatusCode().value());
    }

    @Test
    void userCanCancelOwnPendingRequest() {
        when(users.findByEmail(USER_EMAIL)).thenReturn(Optional.of(account(USER_EMAIL, "USER")));
        HelpRequest existing = request("PENDING", null);
        existing.setRequesterEmail(USER_EMAIL);
        when(requests.findLockedById(11L)).thenReturn(Optional.of(existing));
        when(requests.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertEquals("CANCELLED", controller.cancel(11L, principal(USER_EMAIL)).getStatus());
    }

    @Test
    void cancelledRequestCannotBeReopened() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));
        when(requests.findLockedById(12L)).thenReturn(Optional.of(request("CANCELLED", null)));

        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.status(12L, "APPROVED", principal(NGO_EMAIL))).getStatusCode().value());
    }

    @Test
    void unsupportedStatusIsRejected() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> controller.status(13L, "INVALID", principal(NGO_EMAIL))).getStatusCode().value());
    }

    private AppUser account(String email, String role) {
        AppUser user = new AppUser();
        user.setEmail(email);
        user.setRole(role);
        user.setFullName("Test User");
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
