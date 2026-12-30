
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
import java.util.List;
import java.util.Optional;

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

        RecurringDonation persisted = new RecurringDonation();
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
            var input = new RecurringDonationRequest(
                    "Money", invalid, "WEEKLY", LocalDate.now(), false);

            assertEquals(400, assertThrows(ResponseStatusException.class,
                    () -> controller.create(input, principal(DONOR_EMAIL)))
                    .getStatusCode().value());
        }

        verify(recurringDonations, never()).save(any(RecurringDonation.class));
    }

    @Test
    void resumingOverdueScheduleAdvancesWithoutGeneratingMissedDonations() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));

        RecurringDonation schedule = new RecurringDonation();
        schedule.setDonorEmail(DONOR_EMAIL);
        schedule.setStatus("PAUSED");
        schedule.setFrequency("WEEKLY");
        schedule.setNextScheduledDate(LocalDate.now().minusWeeks(2));

        when(recurringDonations.findByIdAndDonorEmail(9L, DONOR_EMAIL))
                .thenReturn(Optional.of(schedule));
        when(recurringDonationService.save(schedule)).thenReturn(schedule);

        var result = controller.status(9L, "ACTIVE", principal(DONOR_EMAIL));

        assertEquals("ACTIVE", result.getStatus());
        assertEquals(LocalDate.now().plusWeeks(1), result.getNextScheduledDate());
        verify(recurringDonationService, never())
                .createDueDonations(any(LocalDate.class));
    }

    @Test
    void donorCanViewOnlyTheirRecurringSchedules() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));

        List<RecurringDonation> schedules = List.of(
                new RecurringDonation(), new RecurringDonation());

        when(recurringDonations.findByDonorEmailOrderByCreatedAtDesc(DONOR_EMAIL))
                .thenReturn(schedules);

        assertEquals(schedules, controller.all(principal(DONOR_EMAIL)));
        verify(recurringDonations)
                .findByDonorEmailOrderByCreatedAtDesc(DONOR_EMAIL);
    }

    @Test
    void nonDonorCannotAccessRecurringSchedules() {
        String ngoEmail = "ngo@example.test";
        AppUser ngo = new AppUser();
        ngo.setEmail(ngoEmail);
        ngo.setRole("NGO");

        when(users.findByEmail(ngoEmail)).thenReturn(Optional.of(ngo));

        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.all(principal(ngoEmail)))
                .getStatusCode().value());

        verify(recurringDonations, never())
                .findByDonorEmailOrderByCreatedAtDesc(anyString());
    }

    @Test
    void missingUserCannotAccessRecurringSchedules() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.empty());

        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> controller.all(principal(DONOR_EMAIL)))
                .getStatusCode().value());
    }

    @Test
    void rejectsUnsupportedFrequencyAndPastStartDate() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));

        var invalidFrequency = new RecurringDonationRequest(
                "Money", "25", "DAILY", LocalDate.now(), false);

        var pastDate = new RecurringDonationRequest(
                "Money", "25", "WEEKLY", LocalDate.now().minusDays(1), false);

        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> controller.create(invalidFrequency, principal(DONOR_EMAIL)))
                .getStatusCode().value());

        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> controller.create(pastDate, principal(DONOR_EMAIL)))
                .getStatusCode().value());

        verify(recurringDonations, never()).save(any(RecurringDonation.class));
    }

    @Test
    void cannotChangeStatusOfMissingSchedule() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));
        when(recurringDonations.findByIdAndDonorEmail(99L, DONOR_EMAIL))
                .thenReturn(Optional.empty());

        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> controller.status(99L, "PAUSED", principal(DONOR_EMAIL)))
                .getStatusCode().value());

        verify(recurringDonationService, never()).save(any());
    }

    @Test
    void cannotPauseOrCancelAlreadyCancelledSchedule() {
        when(users.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(donor()));

        RecurringDonation schedule = new RecurringDonation();
        schedule.setDonorEmail(DONOR_EMAIL);
        schedule.setStatus("CANCELLED");

        when(recurringDonations.findByIdAndDonorEmail(15L, DONOR_EMAIL))
                .thenReturn(Optional.of(schedule));

        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.status(15L, "PAUSED", principal(DONOR_EMAIL)))
                .getStatusCode().value());

        verify(recurringDonationService, never()).save(any());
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
