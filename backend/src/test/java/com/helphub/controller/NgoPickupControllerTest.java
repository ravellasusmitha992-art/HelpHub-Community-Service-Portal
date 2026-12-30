
package com.helphub.controller;

import com.helphub.model.*;
import com.helphub.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class NgoPickupControllerTest {

    private final AppUserRepository users = mock(AppUserRepository.class);
    private final DonationRepository donations = mock(DonationRepository.class);
    private final DonationPickupRepository pickups = mock(DonationPickupRepository.class);

    private final NgoPickupController controller =
            new NgoPickupController(users, donations, pickups);

    private AppUser account(String role) {
        AppUser u = new AppUser();
        u.setEmail("ngo@example.test");
        u.setRole(role);
        when(users.findByEmail(u.getEmail())).thenReturn(Optional.of(u));
        return u;
    }

    @Test
    void onlyOwnApprovedDonationCanBeCollected() {
        account("NGO");
        Donation d = new Donation();
        d.setNgoEmail("ngo@example.test");
        d.setStatus("APPROVED");

        DonationPickup p = new DonationPickup();
        p.setDonationId(1L);

        when(donations.findLockedById(1L)).thenReturn(Optional.of(d));
        when(pickups.findLockedByIdAndDonationId(2L, 1L)).thenReturn(Optional.of(p));
        when(pickups.save(p)).thenReturn(p);

        assertEquals("COLLECTED",
                controller.collect(1L, 2L, () -> "ngo@example.test").getStatus());
        assertEquals("RECEIVED", d.getStatus());
        verify(donations).save(d);

        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.collect(1L, 2L, () -> "ngo@example.test"))
                .getStatusCode().value());
    }

    @Test
    void otherNgoDonationCannotRevealPickup() {
        account("NGO");
        Donation d = new Donation();
        d.setNgoEmail("other@example.test");

        when(donations.findLockedById(3L)).thenReturn(Optional.of(d));

        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> controller.collect(3L, 2L, () -> "ngo@example.test"))
                .getStatusCode().value());

        verifyNoInteractions(pickups);
    }

    @Test
    void listingRejectsOtherRoles() {
        account("USER");

        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.list(() -> "ngo@example.test"))
                .getStatusCode().value());

        verifyNoInteractions(donations, pickups);
    }

    @Test
    void listingReturnsEmptyWhenNgoHasNoDonations() {
        account("NGO");
        when(donations.findByNgoEmail("ngo@example.test")).thenReturn(List.of());

        assertTrue(controller.list(() -> "ngo@example.test").isEmpty());

        verify(pickups, never())
                .findByDonationIdInOrderByPreferredDateAscPreferredTimeAsc(anyList());
    }

    @Test
    void missingAccountCannotListPickups() {
        when(users.findByEmail("ngo@example.test")).thenReturn(Optional.empty());

        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> controller.list(() -> "ngo@example.test"))
                .getStatusCode().value());

        verifyNoInteractions(donations, pickups);
    }

    @Test
    void collectionReturnsNotFoundWhenDonationDoesNotExist() {
        account("NGO");
        when(donations.findLockedById(10L)).thenReturn(Optional.empty());

        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> controller.collect(10L, 20L, () -> "ngo@example.test"))
                .getStatusCode().value());

        verifyNoInteractions(pickups);
    }

    @Test
    void collectionReturnsNotFoundWhenPickupDoesNotExist() {
        account("NGO");

        Donation d = new Donation();
        d.setNgoEmail("ngo@example.test");
        d.setStatus("APPROVED");

        when(donations.findLockedById(10L)).thenReturn(Optional.of(d));
        when(pickups.findLockedByIdAndDonationId(20L, 10L))
                .thenReturn(Optional.empty());

        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> controller.collect(10L, 20L, () -> "ngo@example.test"))
                .getStatusCode().value());

        verify(pickups, never()).save(any());
        verify(donations, never()).save(any());
    }

    @Test
    void cancelledPickupCannotBeCollected() {
        account("NGO");

        Donation d = new Donation();
        d.setNgoEmail("ngo@example.test");
        d.setStatus("APPROVED");

        DonationPickup p = new DonationPickup();
        p.setStatus("CANCELLED");

        when(donations.findLockedById(10L)).thenReturn(Optional.of(d));
        when(pickups.findLockedByIdAndDonationId(20L, 10L))
                .thenReturn(Optional.of(p));

        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.collect(10L, 20L, () -> "ngo@example.test"))
                .getStatusCode().value());

        verify(pickups, never()).save(any());
        verify(donations, never()).save(any());
    }

    @Test
    void receivedDonationCanBeCollectedWithoutChangingDonationStatus() {
        account("NGO");

        Donation d = new Donation();
        d.setNgoEmail("ngo@example.test");
        d.setStatus("RECEIVED");

        DonationPickup p = new DonationPickup();
        p.setStatus("SCHEDULED");

        when(donations.findLockedById(10L)).thenReturn(Optional.of(d));
        when(pickups.findLockedByIdAndDonationId(20L, 10L))
                .thenReturn(Optional.of(p));
        when(pickups.save(p)).thenReturn(p);

        DonationPickup result =
                controller.collect(10L, 20L, () -> "ngo@example.test");

        assertEquals("COLLECTED", result.getStatus());
        assertEquals("RECEIVED", d.getStatus());
        verify(donations, never()).save(any());
        verify(pickups).save(p);
    }
    @Test
void listingIncludesOnlyEligibleDonationPickups() {
    account("NGO");

    Donation approved = mock(Donation.class);
    when(approved.getId()).thenReturn(1L);
    when(approved.getStatus()).thenReturn("APPROVED");

    Donation received = mock(Donation.class);
    when(received.getId()).thenReturn(2L);
    when(received.getStatus()).thenReturn("RECEIVED");

    Donation cancelled = mock(Donation.class);
    when(cancelled.getId()).thenReturn(3L);
    when(cancelled.getStatus()).thenReturn("CANCELLED");

    Donation pending = mock(Donation.class);
    when(pending.getId()).thenReturn(4L);
    when(pending.getStatus()).thenReturn("PENDING");

    List<DonationPickup> expected = List.of(new DonationPickup());

    when(donations.findByNgoEmail("ngo@example.test"))
            .thenReturn(List.of(approved, received, cancelled, pending));

    when(pickups.findByDonationIdInOrderByPreferredDateAscPreferredTimeAsc(
            List.of(1L, 2L))).thenReturn(expected);

    assertEquals(expected, controller.list(() -> "ngo@example.test"));

    verify(pickups).findByDonationIdInOrderByPreferredDateAscPreferredTimeAsc(
            List.of(1L, 2L));
}

@Test
void completedDonationCanBeCollected() {
    account("NGO");

    Donation donation = new Donation();
    donation.setNgoEmail("ngo@example.test");
    donation.setStatus("COMPLETED");

    DonationPickup pickup = new DonationPickup();
    pickup.setStatus("SCHEDULED");

    when(donations.findLockedById(10L)).thenReturn(Optional.of(donation));
    when(pickups.findLockedByIdAndDonationId(20L, 10L))
            .thenReturn(Optional.of(pickup));
    when(pickups.save(pickup)).thenReturn(pickup);

    assertEquals("COLLECTED",
            controller.collect(10L, 20L, () -> "ngo@example.test").getStatus());

    assertEquals("COMPLETED", donation.getStatus());
    verify(donations, never()).save(any());
}

@Test
void donationWithNullStatusCannotBeCollected() {
    account("NGO");

    Donation donation = new Donation();
    donation.setNgoEmail("ngo@example.test");

    DonationPickup pickup = new DonationPickup();
    pickup.setStatus("SCHEDULED");

    when(donations.findLockedById(10L)).thenReturn(Optional.of(donation));
    when(pickups.findLockedByIdAndDonationId(20L, 10L))
            .thenReturn(Optional.of(pickup));

    assertEquals(409, assertThrows(ResponseStatusException.class,
            () -> controller.collect(10L, 20L, () -> "ngo@example.test"))
            .getStatusCode().value());

    verify(pickups, never()).save(any());
}
}
