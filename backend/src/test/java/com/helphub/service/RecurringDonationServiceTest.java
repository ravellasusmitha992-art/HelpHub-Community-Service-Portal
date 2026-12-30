package com.helphub.service;

import com.helphub.model.Donation;
import com.helphub.model.RecurringDonation;
import com.helphub.repository.DonationRepository;
import com.helphub.repository.RecurringDonationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecurringDonationServiceTest {

    @Mock
    private RecurringDonationRepository recurringDonations;
    @Mock
    private DonationRepository donations;
    @Mock
    private NgoNotificationService ngoNotifications;
    @InjectMocks
    private RecurringDonationService service;

    @Test
    void dueWeeklyScheduleCreatesPendingDonationAndAdvancesItsDate() {
        LocalDate today = LocalDate.now();
        RecurringDonation schedule = schedule(today.minusDays(7), "WEEKLY");

        when(recurringDonations.findByStatusAndNextScheduledDateLessThanEqual("ACTIVE", today))
                .thenReturn(List.of(schedule));

        assertEquals(1, service.createDueDonations(today));
        assertEquals(today.plusDays(7), schedule.getNextScheduledDate());
        verifyDonationCreated(schedule, false);
        verify(recurringDonations).save(schedule);
        verify(ngoNotifications).notifyAllNgos(any(), any());
    }

    @Test
    void noDueSchedulesCreatesNoDonationsOrNotifications() {
        LocalDate today = LocalDate.now();
        when(recurringDonations.findByStatusAndNextScheduledDateLessThanEqual("ACTIVE", today))
                .thenReturn(List.of());

        assertEquals(0, service.createDueDonations(today));

        verifyNoInteractions(donations, ngoNotifications);
        verify(recurringDonations, never()).save(any());
    }

    @Test
    void anonymousSchedulePreservesAnonymousFlagInDonation() {
        LocalDate today = LocalDate.now();
        RecurringDonation schedule = schedule(today, "WEEKLY");
        schedule.setAnonymous(true);

        when(recurringDonations.findByStatusAndNextScheduledDateLessThanEqual("ACTIVE", today))
                .thenReturn(List.of(schedule));

        assertEquals(1, service.createDueDonations(today));

        verify(donations).save(argThat(donation -> donation.isAnonymous()));
    }

    @Test
    void multipleDueSchedulesCreateSeparateDonationsAndNotifications() {
        LocalDate today = LocalDate.now();
        RecurringDonation first = schedule(today.minusDays(7), "WEEKLY");
        RecurringDonation second = schedule(today.minusMonths(1), "MONTHLY");

        when(recurringDonations.findByStatusAndNextScheduledDateLessThanEqual("ACTIVE", today))
                .thenReturn(List.of(first, second));

        assertEquals(2, service.createDueDonations(today));

        verify(donations, times(2)).save(any(Donation.class));
        verify(recurringDonations, times(2)).save(any(RecurringDonation.class));
        verify(ngoNotifications, times(2)).notifyAllNgos(any(), any());
    }

    @Test
    void monthlyScheduleAdvancesBeyondToday() {
        LocalDate today = LocalDate.of(2026, 12, 30);
        RecurringDonation schedule = schedule(LocalDate.of(2026, 10, 30), "MONTHLY");

        when(recurringDonations.findByStatusAndNextScheduledDateLessThanEqual("ACTIVE", today))
                .thenReturn(List.of(schedule));

        assertEquals(1, service.createDueDonations(today));
        assertEquals(LocalDate.of(2027, 1, 30), schedule.getNextScheduledDate());
    }

    private RecurringDonation schedule(LocalDate date, String frequency) {
        RecurringDonation schedule = new RecurringDonation();
        schedule.setDonorEmail("donor@example.test");
        schedule.setDonorName("Test Donor");
        schedule.setDonationType("Food");
        schedule.setItemOrAmount("Groceries");
        schedule.setFrequency(frequency);
        schedule.setNextScheduledDate(date);
        schedule.setStatus("ACTIVE");
        return schedule;
    }

    private void verifyDonationCreated(RecurringDonation schedule, boolean anonymous) {
        verify(donations).save(argThat(donation ->
                donation.getDonorEmail().equals(schedule.getDonorEmail())
                        && donation.getStatus().equals("PENDING")
                        && donation.getItemOrAmount().equals(schedule.getItemOrAmount())
                        && donation.isAnonymous() == anonymous));
    }
}
