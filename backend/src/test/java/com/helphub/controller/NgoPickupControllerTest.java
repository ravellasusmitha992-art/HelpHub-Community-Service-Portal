package com.helphub.controller;

import com.helphub.model.*;
import com.helphub.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NgoPickupControllerTest {
    private final AppUserRepository users=mock(AppUserRepository.class);
    private final DonationRepository donations=mock(DonationRepository.class);
    private final DonationPickupRepository pickups=mock(DonationPickupRepository.class);
    private final NgoPickupController controller=new NgoPickupController(users,donations,pickups);
    private AppUser account(String role){AppUser u=new AppUser();u.setEmail("ngo@example.test");u.setRole(role);when(users.findByEmail(u.getEmail())).thenReturn(Optional.of(u));return u;}
    @Test void onlyOwnApprovedDonationCanBeCollected(){
        account("NGO");
        Donation d=new Donation();d.setNgoEmail("ngo@example.test");d.setStatus("APPROVED");
        DonationPickup p=new DonationPickup();p.setDonationId(1L);
        when(donations.findLockedById(1L)).thenReturn(Optional.of(d));
        when(pickups.findLockedByIdAndDonationId(2L,1L)).thenReturn(Optional.of(p));
        when(pickups.save(p)).thenReturn(p);
        assertEquals("COLLECTED",controller.collect(1L,2L,()->"ngo@example.test").getStatus());
        assertEquals("RECEIVED",d.getStatus());verify(donations).save(d);
        assertEquals(409,assertThrows(ResponseStatusException.class,()->controller.collect(1L,2L,()->"ngo@example.test")).getStatusCode().value());
    }
    @Test void otherNgoDonationCannotRevealPickup(){
        account("NGO");
        Donation d=new Donation();d.setNgoEmail("other@example.test");
        when(donations.findLockedById(3L)).thenReturn(Optional.of(d));
        assertEquals(404,assertThrows(ResponseStatusException.class,()->controller.collect(3L,2L,()->"ngo@example.test")).getStatusCode().value());
        verifyNoInteractions(pickups);
    }
    @Test void listingRejectsOtherRoles(){
        account("USER");
        assertEquals(403,assertThrows(ResponseStatusException.class,()->controller.list(()->"ngo@example.test")).getStatusCode().value());
        verifyNoInteractions(donations,pickups);
    }
}
