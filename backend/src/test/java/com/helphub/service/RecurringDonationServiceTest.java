package com.helphub.service;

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
        RecurringDonation schedule = new RecurringDonation();
        schedule.setDonorEmail("donor@example.test");
        schedule.setDonorName("Test Donor");
        schedule.setDonationType("Food");
        schedule.setItemOrAmount("Groceries");
        schedule.setFrequency("WEEKLY");
        schedule.setNextScheduledDate(today.minusDays(7));
        schedule.setStatus("ACTIVE");
        when(recurringDonations.findByStatusAndNextScheduledDateLessThanEqual("ACTIVE", today))
                .thenReturn(List.of(schedule));

        assertEquals(1, service.createDueDonations(today));
        assertEquals(today.plusDays(7), schedule.getNextScheduledDate());
        verify(donations).save(argThat(donation ->
                donation.getDonorEmail().equals("donor@example.test")
                        && donation.getStatus().equals("PENDING")
                        && donation.getItemOrAmount().equals("Groceries")));
        verify(recurringDonations).save(schedule);
        verify(ngoNotifications).notifyAllNgos(any(), any());
    }
}
