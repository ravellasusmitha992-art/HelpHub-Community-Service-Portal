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
        AppUser ngo = new AppUser();
        ngo.setEmail(NGO_EMAIL);
        ngo.setRole("NGO");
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
        AppUser donor = new AppUser();
        donor.setEmail(donorEmail);
        donor.setRole("DONOR");
        List<Donation> ownDonations = List.of(new Donation());
        when(users.findByEmail(donorEmail)).thenReturn(Optional.of(donor));
        when(donations.findByDonorEmail(donorEmail)).thenReturn(ownDonations);

        assertEquals(ownDonations, controller.all(principal(donorEmail)));
        verify(donations, never()).findAll();
    }

    @Test
    void anonymousIdentityIsHiddenFromPublicDisplayButRetainedForProcessing() {
        AppUser viewer = new AppUser();
        viewer.setEmail("viewer@example.test");
        viewer.setRole("USER");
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
        AppUser donor = new AppUser();
        donor.setEmail(donorEmail);
        donor.setFullName("Private donor");
        donor.setRole("DONOR");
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

    private Principal principal(String email) {
        return () -> email;
    }
}
