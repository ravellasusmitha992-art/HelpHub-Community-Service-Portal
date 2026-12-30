package com.helphub.controller;

import com.helphub.dto.CampaignContributionRequest;
import com.helphub.dto.DonationPickupRequest;
import com.helphub.model.AppUser;
import com.helphub.model.Campaign;
import com.helphub.model.Donation;
import com.helphub.model.DonationPickup;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.CampaignRepository;
import com.helphub.repository.DonationPickupRepository;
import com.helphub.repository.DonationRepository;
import com.helphub.service.NgoNotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DonorFeatureControllerTest {

    private static final String DONOR_EMAIL = "donor@example.test";

    @Mock
    private AppUserRepository users;
    @Mock
    private CampaignRepository campaigns;
    @Mock
    private DonationRepository donations;
    @Mock
    private DonationPickupRepository pickups;
    @Mock
    private NgoNotificationService ngoNotifications;
    @InjectMocks
    private DonorFeatureController controller;

    @Test
    void donorCanContributeAnonymouslyToAnActiveCampaign() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));
        Campaign campaign = spy(new Campaign());
        when(campaign.getId()).thenReturn(31L);
        campaign.setCreatedByNgoEmail("ngo@example.test");
        campaign.setTitle("Food drive");
        campaign.setStatus("ACTIVE");
        campaign.setStartDate(LocalDate.now().minusDays(1));
        campaign.setEndDate(LocalDate.now().plusDays(2));
        when(campaigns.findLockedById(31L)).thenReturn(Optional.of(campaign));
        when(donations.save(any(Donation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Donation contribution = controller.contribute(
                31L, new CampaignContributionRequest(new BigDecimal("25.50"), true),
                principal(DONOR_EMAIL));

        assertEquals(DONOR_EMAIL, contribution.getDonorEmail());
        assertEquals("Money", contribution.getDonationType());
        assertEquals(new BigDecimal("25.50"), contribution.getAmount());
        assertEquals(31L, contribution.getCampaignId());
        assertTrue(contribution.isAnonymous());
        assertEquals("ngo@example.test", contribution.getNgoEmail());
    }

    @Test
    void pickupCanBeScheduledOnlyForAnOwnedItemDonation() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));
        Donation donation = new Donation();
        donation.setDonorEmail(DONOR_EMAIL);
        donation.setDonationType("Food");
        donation.setStatus("PENDING");
        when(donations.findLockedById(9L)).thenReturn(Optional.of(donation));
        when(pickups.existsByDonationIdAndStatus(9L, "SCHEDULED")).thenReturn(false);
        when(pickups.save(any(DonationPickup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DonationPickup pickup = controller.schedulePickup(
                9L,
                new DonationPickupRequest(
                        "10 Main Street",
                        LocalDate.now().plusDays(1),
                        LocalTime.of(10, 30)),
                principal(DONOR_EMAIL));

        assertEquals(DONOR_EMAIL, pickup.getDonorEmail());
        assertEquals(9L, pickup.getDonationId());
        assertEquals("10 Main Street", pickup.getAddress());
        assertEquals("SCHEDULED", pickup.getStatus());
    }

    @Test
    void donorCannotSchedulePickupForAnotherDonorsDonation() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));
        Donation donation = new Donation();
        donation.setDonorEmail("different-donor@example.test");
        donation.setDonationType("Books");
        donation.setStatus("PENDING");
        when(donations.findLockedById(10L)).thenReturn(Optional.of(donation));

        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> controller.schedulePickup(
                        10L,
                        new DonationPickupRequest(
                                "10 Main Street",
                                LocalDate.now().plusDays(1),
                                LocalTime.of(10, 30)),
                        principal(DONOR_EMAIL)))
                .getStatusCode().value());
        verify(pickups, never()).save(any(DonationPickup.class));
    }

    @Test
    void rejectsCampaignAmountsOutsideCurrencyBounds() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));
        Campaign campaign = new Campaign();
        campaign.setStatus("ACTIVE");
        campaign.setStartDate(LocalDate.now().minusDays(1));
        campaign.setEndDate(LocalDate.now().plusDays(1));
        when(campaigns.findLockedById(20L)).thenReturn(Optional.of(campaign));
        for (String value : java.util.List.of("1.001","1000000000","0","1E+1000")) {
            assertEquals(400,assertThrows(ResponseStatusException.class,
                    ()->controller.contribute(20L,new CampaignContributionRequest(new BigDecimal(value),false),
                            principal(DONOR_EMAIL))).getStatusCode().value());
        }
        org.mockito.Mockito.verify(donations,org.mockito.Mockito.never()).save(any(Donation.class));
    }

    @Test void dateEligibleUpcomingCampaignAcceptsContribution() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));
        Campaign campaign=spy(new Campaign());when(campaign.getId()).thenReturn(21L);
        campaign.setStatus("UPCOMING");campaign.setStartDate(LocalDate.now());campaign.setEndDate(LocalDate.now().plusDays(1));
        campaign.setTitle("Drive");campaign.setCreatedByNgoEmail("ngo@example.test");
        when(campaigns.findLockedById(21L)).thenReturn(Optional.of(campaign));
        when(donations.save(any(Donation.class))).thenAnswer(invocation->invocation.getArgument(0));
        assertEquals(21L,controller.contribute(21L,new CampaignContributionRequest(new BigDecimal("25.00"),false),principal(DONOR_EMAIL)).getCampaignId());
    }

    @Test void donorCanRescheduleOnlyAnOwnedScheduledPickup() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));
        DonationPickup pickup=new DonationPickup();pickup.setDonorEmail(DONOR_EMAIL);
        when(pickups.findByIdAndDonorEmail(8L,DONOR_EMAIL)).thenReturn(Optional.of(pickup));
        when(pickups.save(pickup)).thenReturn(pickup);
        var details=new DonationPickupRequest("  New address  ",LocalDate.now().plusDays(2),LocalTime.NOON);
        assertEquals("New address",controller.reschedulePickup(8L,details,principal(DONOR_EMAIL)).getAddress());
        pickup.setStatus("CANCELLED");
        assertEquals(409,assertThrows(ResponseStatusException.class,()->controller.reschedulePickup(8L,details,principal(DONOR_EMAIL))).getStatusCode().value());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->controller.reschedulePickup(9L,details,principal(DONOR_EMAIL))).getStatusCode().value());
        verify(pickups,times(1)).save(pickup);
    }

    @Test void withdrawalChecksOwnershipAndActivePickup() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));
        Donation d=new Donation();d.setDonorEmail(DONOR_EMAIL);
        when(donations.findLockedById(15L)).thenReturn(Optional.of(d));
        when(pickups.existsByDonationIdAndStatus(15L,"SCHEDULED")).thenReturn(true,false);
        when(donations.save(d)).thenReturn(d);
        assertEquals(409,assertThrows(ResponseStatusException.class,()->controller.withdraw(15L,principal(DONOR_EMAIL))).getStatusCode().value());
        assertEquals("CANCELLED",controller.withdraw(15L,principal(DONOR_EMAIL)).getStatus());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->controller.withdraw(15L,principal(DONOR_EMAIL))).getStatusCode().value());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->controller.withdraw(16L,principal(DONOR_EMAIL))).getStatusCode().value());
        verify(donations,times(1)).save(d);
    }

    @Test
    void nonDonorCannotAccessCampaignsOrPickups() {
        AppUser user = new AppUser();
        user.setEmail("user@example.test");
        user.setRole("USER");

        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));

        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.activeCampaigns(principal(user.getEmail())))
                .getStatusCode().value());

        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.pickups(principal(user.getEmail())))
                .getStatusCode().value());

        verifyNoInteractions(campaigns, pickups);
    }

    @Test
    void missingDonorCannotWithdrawDonation() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.empty());

        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> controller.withdraw(15L, principal(DONOR_EMAIL)))
                .getStatusCode().value());

        verifyNoInteractions(donations, pickups);
    }

    @Test
    void donorCannotWithdrawDonationWithInvalidStatus() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));

        Donation donation = new Donation();
        donation.setDonorEmail(DONOR_EMAIL);
        donation.setStatus("APPROVED");

        when(donations.findLockedById(17L)).thenReturn(Optional.of(donation));

        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.withdraw(17L, principal(DONOR_EMAIL)))
                .getStatusCode().value());

        verify(donations, never()).save(any(Donation.class));
    }

    @Test
    void donorCannotSchedulePickupForMoneyDonation() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));

        Donation donation = new Donation();
        donation.setDonorEmail(DONOR_EMAIL);
        donation.setDonationType("Money");
        donation.setStatus("PENDING");

        when(donations.findLockedById(18L)).thenReturn(Optional.of(donation));

        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.schedulePickup(
                        18L,
                        new DonationPickupRequest(
                                "10 Main Street",
                                LocalDate.now().plusDays(1),
                                LocalTime.of(10, 30)),
                        principal(DONOR_EMAIL)))
                .getStatusCode().value());

        verify(pickups, never()).save(any(DonationPickup.class));
    }

    @Test
    void donorCanCancelOnlyAnOwnedScheduledPickup() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));

        DonationPickup pickup = new DonationPickup();
        pickup.setDonorEmail(DONOR_EMAIL);
        pickup.setStatus("SCHEDULED");

        when(pickups.findByIdAndDonorEmail(25L, DONOR_EMAIL))
                .thenReturn(Optional.of(pickup));
        when(pickups.save(pickup)).thenReturn(pickup);

        DonationPickup cancelled = controller.cancelPickup(
                25L, principal(DONOR_EMAIL));

        assertEquals("CANCELLED", cancelled.getStatus());

        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.cancelPickup(25L, principal(DONOR_EMAIL)))
                .getStatusCode().value());

        verify(pickups, times(1)).save(pickup);
    }


    private AppUser donor() {
        AppUser donor = new AppUser();
        donor.setEmail(DONOR_EMAIL);
        donor.setFullName("Test Donor");
        donor.setRole("DONOR");
        return donor;
    }

    private Principal principal(String email) {
        return () -> email;
    }
}
