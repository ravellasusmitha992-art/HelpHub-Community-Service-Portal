package com.helphub.controller;

import com.helphub.dto.RecurringDonationRequest;
import com.helphub.model.AppUser;
import com.helphub.model.RecurringDonation;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.RecurringDonationRepository;
import com.helphub.service.RecurringDonationService;
import com.helphub.validation.DonationRules;
import com.helphub.validation.RecurringDates;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/donor/recurring")
@CrossOrigin(origins = "http://localhost:5173")
public class RecurringDonationController {

    private final AppUserRepository users;
    private final RecurringDonationRepository recurringDonations;
    private final RecurringDonationService recurringDonationService;

    public RecurringDonationController(
            AppUserRepository users,
            RecurringDonationRepository recurringDonations,
            RecurringDonationService recurringDonationService) {
        this.users = users;
        this.recurringDonations = recurringDonations;
        this.recurringDonationService = recurringDonationService;
    }

    @GetMapping
    public List<RecurringDonation> all(Principal principal) {
        AppUser donor = requireDonor(principal);
        return recurringDonations.findByDonorEmailOrderByCreatedAtDesc(donor.getEmail());
    }

    @PostMapping
    public RecurringDonation create(
            @RequestBody RecurringDonationRequest request,
            Principal principal) {
        AppUser donor = requireDonor(principal);
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Donation schedule details are required.");
        }
        final String type;
        String itemOrAmount;
        try {
            type = DonationRules.type(request.donationType());
            itemOrAmount = DonationRules.details(request.itemOrAmount());
        } catch (IllegalArgumentException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, invalid.getMessage());
        }
        if (request.frequency() == null
                || !Set.of("WEEKLY", "MONTHLY").contains(request.frequency())
                || request.startDate() == null
                || request.startDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Enter a donation frequency and valid start date.");
        }
        if ("Money".equals(type)) {
            try {
                BigDecimal amount = new BigDecimal(itemOrAmount);
                if (!DonationRules.validMoney(amount)) throw new NumberFormatException();
                itemOrAmount = amount.stripTrailingZeros().toPlainString();
            } catch (NumberFormatException exception) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Enter a positive monetary amount up to 999999999.99 with at most two decimals.");
            }
        }
        RecurringDonation schedule = new RecurringDonation();
        schedule.setDonorEmail(donor.getEmail());
        schedule.setDonorName(donor.getFullName());
        schedule.setDonationType(type);
        schedule.setItemOrAmount(itemOrAmount);
        schedule.setFrequency(request.frequency());
        schedule.setNextScheduledDate(request.startDate());
        schedule.setAnonymous(request.anonymous());
        schedule.setStatus("ACTIVE");
        return recurringDonations.save(schedule);
    }

    @PatchMapping("/{id}/status")
    @Transactional
    public RecurringDonation status(
            @PathVariable Long id,
            @RequestParam String status,
            Principal principal) {
        AppUser donor = requireDonor(principal);
        RecurringDonation schedule = recurringDonations
                .findByIdAndDonorEmail(id, donor.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        boolean valid = "ACTIVE".equals(schedule.getStatus())
                    && ("PAUSED".equals(status) || "CANCELLED".equals(status))
                || "PAUSED".equals(schedule.getStatus())
                    && ("ACTIVE".equals(status) || "CANCELLED".equals(status));
        if (!valid) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Invalid recurring donation status change.");
        }
        if ("ACTIVE".equals(status)) {
            schedule.setNextScheduledDate(RecurringDates.nextFuture(
                    schedule.getNextScheduledDate(),schedule.getFrequency(),LocalDate.now()));
        }
        schedule.setStatus(status);
        return recurringDonationService.save(schedule);
    }

    private AppUser requireDonor(Principal principal) {
        AppUser actor = users.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (!"DONOR".equals(actor.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return actor;
    }
}
