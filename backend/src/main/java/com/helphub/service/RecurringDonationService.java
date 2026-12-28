package com.helphub.service;

import com.helphub.model.Donation;
import com.helphub.model.RecurringDonation;
import com.helphub.repository.DonationRepository;
import com.helphub.repository.RecurringDonationRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class RecurringDonationService {

    private final RecurringDonationRepository recurringDonations;
    private final DonationRepository donations;
    private final NgoNotificationService ngoNotifications;

    public RecurringDonationService(
            RecurringDonationRepository recurringDonations,
            DonationRepository donations,
            NgoNotificationService ngoNotifications) {
        this.recurringDonations = recurringDonations;
        this.donations = donations;
        this.ngoNotifications = ngoNotifications;
    }

    @Transactional
    @Scheduled(cron = "0 0 0 * * *")
    public void createDueDonations() {
        createDueDonations(LocalDate.now());
    }

    @Transactional
    public int createDueDonations(LocalDate today) {
        List<RecurringDonation> due =
                recurringDonations.findByStatusAndNextScheduledDateLessThanEqual("ACTIVE", today);
        for (RecurringDonation schedule : due) {
            Donation donation = new Donation();
            donation.setDonorName(schedule.getDonorName());
            donation.setDonorEmail(schedule.getDonorEmail());
            donation.setDonationType(schedule.getDonationType());
            donation.setItemOrAmount(schedule.getItemOrAmount());
            donation.setAnonymous(schedule.isAnonymous());
            donation.setStatus("PENDING");
            donations.save(donation);

            LocalDate next = schedule.getNextScheduledDate();
            do {
                next = "WEEKLY".equals(schedule.getFrequency())
                        ? next.plusWeeks(1)
                        : next.plusMonths(1);
            } while (!next.isAfter(today));
            schedule.setNextScheduledDate(next);
            recurringDonations.save(schedule);
            ngoNotifications.notifyAllNgos(
                    "Scheduled donation",
                    "A scheduled " + schedule.getDonationType() + " donation is ready for processing.");
        }
        return due.size();
    }

    public RecurringDonation save(RecurringDonation schedule) {
        return recurringDonations.save(schedule);
    }
}
