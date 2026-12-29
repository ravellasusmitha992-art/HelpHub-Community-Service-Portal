package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.model.Donation;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.DonationRepository;
import com.helphub.service.NgoNotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DonationCreationValidationTest {
    private final AppUserRepository users=mock(AppUserRepository.class);
    private final DonationRepository donations=mock(DonationRepository.class);
    private final NgoNotificationService notifications=mock(NgoNotificationService.class);
    private final DonationController controller=new DonationController(donations,users,notifications);

    private void role(String role) {
        AppUser user=new AppUser();user.setRole(role);user.setEmail("actor@example.test");user.setFullName("Actor");
        when(users.findByEmail("actor@example.test")).thenReturn(Optional.of(user));
    }
    @Test void ignoresSubmittedCampaignAndNgoFields() {
        role("DONOR");
        when(donations.save(any(Donation.class))).thenAnswer(invocation->invocation.getArgument(0));
        Donation input=new Donation();input.setDonationType("Food");input.setItemOrAmount("Rice");
        input.setDonorEmail("other@example.test");input.setNgoEmail("ngo@example.test");
        input.setCampaignId(99L);input.setStatus("COMPLETED");
        Donation saved=controller.add(input,()->"actor@example.test");
        assertNotSame(saved,input);
        assertEquals("actor@example.test",saved.getDonorEmail());
        assertNull(saved.getNgoEmail());assertNull(saved.getCampaignId());
        assertEquals("PENDING",saved.getStatus());
    }
    @Test void validatesMoneyForDonor() {
        role("DONOR");
        Donation input=new Donation();input.setDonationType("Money");input.setItemOrAmount("1.001");
        assertEquals(400,assertThrows(ResponseStatusException.class,
                ()->controller.add(input,()->"actor@example.test")).getStatusCode().value());
        verifyNoInteractions(donations,notifications);
    }
    @Test void communityMemberCannotSubmitDonorRecord() {
        role("USER");
        assertEquals(403,assertThrows(ResponseStatusException.class,
                ()->controller.add(new Donation(),()->"actor@example.test")).getStatusCode().value());
        verifyNoInteractions(donations,notifications);
    }
}
