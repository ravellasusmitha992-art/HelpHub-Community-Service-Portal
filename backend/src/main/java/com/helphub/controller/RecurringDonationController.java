package com.helphub.controller;

import com.helphub.dto.RecurringDonationRequest;
import com.helphub.model.AppUser;
import com.helphub.model.RecurringDonation;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.RecurringDonationRepository;
import com.helphub.service.RecurringDonationService;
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

    private static final Set<String> DONATION_TYPES =
            Set.of("Food", "Clothes", "Money", "Medical supplies", "Books");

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
        String type = request.donationType() == null ? "" : request.donationType().trim();
        String itemOrAmount = request.itemOrAmount() == null
                ? ""
                : request.itemOrAmount().trim();
        if (!DONATION_TYPES.contains(type)
                || itemOrAmount.isBlank()
                || request.frequency() == null
                || !Set.of("WEEKLY", "MONTHLY").contains(request.frequency())
                || request.startDate() == null
                || request.startDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Enter a donation type, details, frequency and valid start date.");
        }
        if ("Money".equals(type)) {
            try {
                if (new BigDecimal(itemOrAmount).compareTo(BigDecimal.ZERO) <= 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException exception) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Enter a positive monetary amount.");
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
