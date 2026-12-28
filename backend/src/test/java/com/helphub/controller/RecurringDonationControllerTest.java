package com.helphub.controller;

import com.helphub.dto.RecurringDonationRequest;
import com.helphub.model.AppUser;
import com.helphub.model.RecurringDonation;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.RecurringDonationRepository;
import com.helphub.service.RecurringDonationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecurringDonationControllerTest {

    private static final String DONOR_EMAIL = "donor@example.test";

    @Mock
    private AppUserRepository users;
    @Mock
    private RecurringDonationRepository recurringDonations;
    @Mock
    private RecurringDonationService recurringDonationService;
    @InjectMocks
    private RecurringDonationController controller;

    @Test
    void donorCreatesWeeklyScheduleAndCanPauseIt() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));
        when(recurringDonations.save(any(RecurringDonation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        RecurringDonation schedule = controller.create(
                new RecurringDonationRequest(
                        "Money", "25.00", "WEEKLY", LocalDate.now(), true),
                principal(DONOR_EMAIL));
        RecurringDonation persisted = spy(new RecurringDonation());
        persisted.setDonorEmail(DONOR_EMAIL);
        persisted.setStatus("ACTIVE");
        when(recurringDonations.findByIdAndDonorEmail(7L, DONOR_EMAIL))
                .thenReturn(Optional.of(persisted));
        when(recurringDonationService.save(persisted)).thenReturn(persisted);

        assertEquals(DONOR_EMAIL, schedule.getDonorEmail());
        assertEquals("ACTIVE", schedule.getStatus());
        assertTrue(schedule.isAnonymous());
        assertEquals("PAUSED",
                controller.status(7L, "PAUSED", principal(DONOR_EMAIL)).getStatus());
        assertEquals("CANCELLED",
                controller.status(7L, "CANCELLED", principal(DONOR_EMAIL)).getStatus());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.status(7L, "ACTIVE", principal(DONOR_EMAIL)))
                .getStatusCode().value());
    }

    @Test
    void donorCannotManageAnotherDonorsSchedule() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));

        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> controller.status(91L, "PAUSED", principal(DONOR_EMAIL)))
                .getStatusCode().value());
    }

    @Test
    void rejectsExcessPrecisionAndAmountsBeforeScheduling() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));
        for (String invalid : List.of("1.001", "1000000000", "-1", "1E+1000")) {
            var input = new RecurringDonationRequest("Money",invalid,"WEEKLY",LocalDate.now(),false);
            assertEquals(400,assertThrows(ResponseStatusException.class,
                    () -> controller.create(input,principal(DONOR_EMAIL))).getStatusCode().value());
        }
        verify(recurringDonations, never()).save(any(RecurringDonation.class));
    }

    @Test void resumingOverdueScheduleAdvancesWithoutGeneratingMissedDonations() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));
        RecurringDonation schedule=new RecurringDonation();schedule.setDonorEmail(DONOR_EMAIL);
        schedule.setStatus("PAUSED");schedule.setFrequency("WEEKLY");schedule.setNextScheduledDate(LocalDate.now().minusWeeks(2));
        when(recurringDonations.findByIdAndDonorEmail(9L,DONOR_EMAIL)).thenReturn(Optional.of(schedule));
        when(recurringDonationService.save(schedule)).thenReturn(schedule);
        var result=controller.status(9L,"ACTIVE",principal(DONOR_EMAIL));
        assertEquals("ACTIVE",result.getStatus());assertEquals(LocalDate.now().plusWeeks(1),result.getNextScheduledDate());
        verify(recurringDonationService,never()).createDueDonations(any(LocalDate.class));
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
