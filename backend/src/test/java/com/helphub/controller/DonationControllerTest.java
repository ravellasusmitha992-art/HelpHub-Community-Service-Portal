
package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.model.Donation;
import com.helphub.dto.DonationView;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.DonationRepository;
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
class DonationControllerTest {

    private static final String NGO_EMAIL = "ngo@example.test";

    @Mock private DonationRepository donations;
    @Mock private AppUserRepository users;
    @Mock private NgoNotificationService ngoNotifications;
    @InjectMocks private DonationController controller;

    @Test
    void ngoClaimsDonationAndAdvancesOnlyThroughValidStatuses() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(user(NGO_EMAIL, "NGO")));
        Donation donation = new Donation();
        donation.setStatus("PENDING");
        when(donations.findLockedById(8L)).thenReturn(Optional.of(donation));
        when(donations.save(donation)).thenReturn(donation);

        assertEquals("APPROVED", controller.status(8L, "APPROVED", principal(NGO_EMAIL)).getStatus());
        assertEquals(NGO_EMAIL, donation.getNgoEmail());
        assertEquals("RECEIVED", controller.status(8L, "RECEIVED", principal(NGO_EMAIL)).getStatus());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.status(8L, "PENDING", principal(NGO_EMAIL))).getStatusCode().value());
    }

    @Test
    void donorHistoryIsRestrictedToAuthenticatedDonor() {
        String email = "donor@example.test";
        List<Donation> own = List.of(new Donation());
        when(users.findByEmail(email)).thenReturn(Optional.of(user(email, "DONOR")));
        when(donations.findByDonorEmail(email)).thenReturn(own);
        assertEquals(own, controller.all(principal(email)));
        verify(donations, never()).findAll();
    }

    @Test
    void anonymousIdentityIsHiddenFromPublicDisplayButRetainedForProcessing() {
        AppUser viewer = user("viewer@example.test", "USER");
        Donation donation = new Donation();
        donation.setDonorName("Private donor");
        donation.setDonorEmail("private@example.test");
        donation.setAnonymous(true);
        when(users.findByEmail(viewer.getEmail())).thenReturn(Optional.of(viewer));
        when(donations.findAll()).thenReturn(List.of(donation));

        DonationView view = assertInstanceOf(DonationView.class,
                controller.all(principal(viewer.getEmail())).get(0));
        assertEquals("Anonymous donor", view.donorName());
        assertNull(view.donorEmail());
        assertTrue(view.anonymous());
        assertEquals("Private donor", donation.getDonorName());
    }

    @Test
    void authenticatedDonorCanSaveAnonymousDonation() {
        String email = "donor@example.test";
        AppUser donor = user(email, "DONOR");
        donor.setFullName("Private donor");
        when(users.findByEmail(email)).thenReturn(Optional.of(donor));
        when(donations.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Donation submitted = new Donation();
        submitted.setDonationType("Food");
        submitted.setItemOrAmount("Groceries");
        submitted.setAnonymous(true);

        Donation saved = controller.add(submitted, principal(email));
        assertTrue(saved.isAnonymous());
        assertEquals("Private donor", saved.getDonorName());
        assertEquals(email, saved.getDonorEmail());
    }

    @Test
    void ngoCanViewUnassignedAndOwnDonations() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(user(NGO_EMAIL, "NGO")));
        Donation unassigned = new Donation();
        Donation assigned = new Donation();
        when(donations.findByNgoEmailIsNull()).thenReturn(List.of(unassigned));
        when(donations.findByNgoEmail(NGO_EMAIL)).thenReturn(List.of(assigned));

        List<?> result = controller.all(principal(NGO_EMAIL));
        assertEquals(2, result.size());
        assertTrue(result.contains(unassigned));
        assertTrue(result.contains(assigned));
    }

    @Test
    void adminCanViewAllDonations() {
        String email = "admin@example.test";
        List<Donation> all = List.of(new Donation(), new Donation());
        when(users.findByEmail(email)).thenReturn(Optional.of(user(email, "ADMIN")));
        when(donations.findAll()).thenReturn(all);
        assertEquals(all, controller.all(principal(email)));
    }

    @Test
    void ngoCanClaimAnApprovedUnassignedDonation() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(user(NGO_EMAIL, "NGO")));
        Donation donation = new Donation();
        donation.setStatus("APPROVED");
        when(donations.findLockedById(10L)).thenReturn(Optional.of(donation));
        when(donations.save(donation)).thenReturn(donation);

        assertEquals(NGO_EMAIL, controller.claim(10L, principal(NGO_EMAIL)).getNgoEmail());
    }

    @Test
    void nonNgoCannotClaimDonation() {
        String email = "donor@example.test";
        when(users.findByEmail(email)).thenReturn(Optional.of(user(email, "DONOR")));
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.claim(10L, principal(email))).getStatusCode().value());
        verify(donations, never()).findLockedById(anyLong());
    }

    @Test
    void ngoCannotClaimAlreadyAssignedOrUnapprovedDonation() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(user(NGO_EMAIL, "NGO")));
        Donation assigned = new Donation();
        assigned.setStatus("APPROVED");
        assigned.setNgoEmail("other@example.test");
        when(donations.findLockedById(11L)).thenReturn(Optional.of(assigned));

        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.claim(11L, principal(NGO_EMAIL))).getStatusCode().value());

        Donation pending = new Donation();
        pending.setStatus("PENDING");
        when(donations.findLockedById(12L)).thenReturn(Optional.of(pending));
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.claim(12L, principal(NGO_EMAIL))).getStatusCode().value());
    }

    @Test
    void nonDonorCannotCreateDonation() {
        String email = "user@example.test";
        when(users.findByEmail(email)).thenReturn(Optional.of(user(email, "USER")));
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.add(new Donation(), principal(email))).getStatusCode().value());
    }

    @Test
    void missingDonationReturnsBadRequest() {
        String email = "donor@example.test";
        when(users.findByEmail(email)).thenReturn(Optional.of(user(email, "DONOR")));
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> controller.add(null, principal(email))).getStatusCode().value());
    }

    @Test
    void missingDonationReturnsNotFoundWhenClaiming() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(user(NGO_EMAIL, "NGO")));
        when(donations.findLockedById(99L)).thenReturn(Optional.empty());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> controller.claim(99L, principal(NGO_EMAIL))).getStatusCode().value());
    }

    @Test
    void donorCannotChangeDonationStatus() {
        String email = "donor@example.test";
        when(users.findByEmail(email)).thenReturn(Optional.of(user(email, "DONOR")));
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.status(8L, "APPROVED", principal(email))).getStatusCode().value());
        verify(donations, never()).findLockedById(anyLong());
    }

    @Test
    void adminCanUpdateDonationStatus() {
        String email = "admin@example.test";
        when(users.findByEmail(email)).thenReturn(Optional.of(user(email, "ADMIN")));
        Donation donation = new Donation();
        donation.setStatus("PENDING");
        when(donations.findLockedById(20L)).thenReturn(Optional.of(donation));
        when(donations.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertEquals("APPROVED", controller.status(20L, "APPROVED", principal(email)).getStatus());
    }

    private AppUser user(String email, String role) {
        AppUser user = new AppUser();
        user.setEmail(email);
        user.setRole(role);
        user.setFullName("Test User");
        return user;
    }

    private Principal principal(String email) {
        return () -> email;
    }
}
