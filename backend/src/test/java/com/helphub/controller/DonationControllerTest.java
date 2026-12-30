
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

    @Mock
    private DonationRepository donations;
    @Mock
    private AppUserRepository users;
    @Mock
    private NgoNotificationService ngoNotifications;
    @InjectMocks
    private DonationController controller;

    @Test
    void ngoClaimsDonationAndAdvancesOnlyThroughValidStatuses() {
        AppUser ngo = user(NGO_EMAIL, "NGO");
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(ngo));
        Donation donation = new Donation();
        donation.setStatus("PENDING");
        when(donations.findLockedById(8L)).thenReturn(Optional.of(donation));
        when(donations.save(donation)).thenReturn(donation);

        assertEquals("APPROVED",
                controller.status(8L, "APPROVED", principal(NGO_EMAIL)).getStatus());
        assertEquals(NGO_EMAIL, donation.getNgoEmail());
        assertEquals("RECEIVED",
                controller.status(8L, "RECEIVED", principal(NGO_EMAIL)).getStatus());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.status(8L, "PENDING", principal(NGO_EMAIL)))
                .getStatusCode().value());
    }

    @Test
    void donorHistoryIsRestrictedToAuthenticatedDonor() {
        String donorEmail = "donor@example.test";
        AppUser donor = user(donorEmail, "DONOR");
        List<Donation> ownDonations = List.of(new Donation());
        when(users.findByEmail(donorEmail)).thenReturn(Optional.of(donor));
        when(donations.findByDonorEmail(donorEmail)).thenReturn(ownDonations);

        assertEquals(ownDonations, controller.all(principal(donorEmail)));
        verify(donations, never()).findAll();
    }

    @Test
    void anonymousIdentityIsHiddenFromPublicDisplayButRetainedForProcessing() {
        AppUser viewer = user("viewer@example.test", "USER");
        Donation anonymousDonation = new Donation();
        anonymousDonation.setDonorName("Private donor");
        anonymousDonation.setDonorEmail("private@example.test");
        anonymousDonation.setAnonymous(true);
        when(users.findByEmail(viewer.getEmail())).thenReturn(Optional.of(viewer));
        when(donations.findAll()).thenReturn(List.of(anonymousDonation));

        DonationView view = assertInstanceOf(
                DonationView.class, controller.all(principal(viewer.getEmail())).get(0));

        assertEquals("Anonymous donor", view.donorName());
        assertNull(view.donorEmail());
        assertTrue(view.anonymous());
        assertEquals("Private donor", anonymousDonation.getDonorName());
        assertEquals("private@example.test", anonymousDonation.getDonorEmail());
    }

    @Test
    void authenticatedDonorCanSaveAnAnonymousDonationWithPrivateOwnership() {
        String donorEmail = "donor@example.test";
        AppUser donor = user(donorEmail, "DONOR");
        donor.setFullName("Private donor");
        when(users.findByEmail(donorEmail)).thenReturn(Optional.of(donor));
        when(donations.save(any(Donation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        Donation submitted = new Donation();
        submitted.setDonationType("Food");
        submitted.setItemOrAmount("Groceries");
        submitted.setAnonymous(true);

        Donation saved = controller.add(submitted, principal(donorEmail));

        assertTrue(saved.isAnonymous());
        assertEquals("Private donor", saved.getDonorName());
        assertEquals(donorEmail, saved.getDonorEmail());
    }

    @Test
    void ngoCanViewUnassignedAndOwnDonations() {
        AppUser ngo = user(NGO_EMAIL, "NGO");
        Donation unassigned = new Donation();
        Donation assigned = new Donation();

        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(ngo));
        when(donations.findByNgoEmailIsNull()).thenReturn(List.of(unassigned));
        when(donations.findByNgoEmail(NGO_EMAIL)).thenReturn(List.of(assigned));

        List<?> result = controller.all(principal(NGO_EMAIL));

        assertEquals(2, result.size());
        assertTrue(result.contains(unassigned));
        assertTrue(result.contains(assigned));
        verify(donations, never()).findAll();
    }

    @Test
    void adminCanViewAllDonations() {
        String adminEmail = "admin@example.test";
        AppUser admin = user(adminEmail, "ADMIN");
        List<Donation> allDonations = List.of(new Donation(), new Donation());

        when(users.findByEmail(adminEmail)).thenReturn(Optional.of(admin));
        when(donations.findAll()).thenReturn(allDonations);

        assertEquals(allDonations, controller.all(principal(adminEmail)));
        verify(donations, times(1)).findAll();
    }

    @Test
    void ngoCanClaimAnApprovedUnassignedDonation() {
        when(users.findByEmail(NGO_EMAIL))
                .thenReturn(Optional.of(user(NGO_EMAIL, "NGO")));

        Donation donation = new Donation();
        donation.setStatus("APPROVED");

        when(donations.findLockedById(10L)).thenReturn(Optional.of(donation));
        when(donations.save(donation)).thenReturn(donation);

        Donation claimed = controller.claim(10L, principal(NGO_EMAIL));

        assertEquals(NGO_EMAIL, claimed.getNgoEmail());
        verify(donations).save(donation);
    }

    @Test
    void nonNgoCannotClaimDonation() {
        String donorEmail = "donor@example.test";
        when(users.findByEmail(donorEmail))
                .thenReturn(Optional.of(user(donorEmail, "DONOR")));

        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.claim(10L, principal(donorEmail)))
                .getStatusCode().value());

        verify(donations, never()).findLockedById(anyLong());
        verify(donations, never()).save(any());
    }

    @Test
    void ngoCannotClaimAlreadyAssignedOrUnapprovedDonation() {
        when(users.findByEmail(NGO_EMAIL))
                .thenReturn(Optional.of(user(NGO_EMAIL, "NGO")));

        Donation assigned = new Donation();
        assigned.setStatus("APPROVED");
        assigned.setNgoEmail("another-ngo@example.test");

        when(donations.findLockedById(11L)).thenReturn(Optional.of(assigned));

        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.claim(11L, principal(NGO_EMAIL)))
                .getStatusCode().value());

        Donation pending = new Donation();
        pending.setStatus("PENDING");
        when(donations.findLockedById(12L)).thenReturn(Optional.of(pending));

        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.claim(12L, principal(NGO_EMAIL)))
                .getStatusCode().value());

        verify(donations, never()).save(any());
    }

    private AppUser user(String email, String role) {
        AppUser user = new AppUser();
        user.setEmail(email);
        user.setRole(role);
        return user;
    }

    private Principal principal(String email) {
        return () -> email;
    }
}
