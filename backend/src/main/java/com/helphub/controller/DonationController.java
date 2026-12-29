package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.model.Donation;
import com.helphub.dto.DonationView;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.DonationRepository;
import com.helphub.service.NgoNotificationService;
import com.helphub.validation.DonationRules;
import com.helphub.validation.DonationWorkflow;
import com.helphub.validation.InputRules;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/donations")
public class DonationController {

    private final DonationRepository donations;
    private final AppUserRepository users;
    private final NgoNotificationService ngoNotifications;

    public DonationController(
            DonationRepository donations,
            AppUserRepository users,
            NgoNotificationService ngoNotifications) {
        this.donations = donations;
        this.users = users;
        this.ngoNotifications = ngoNotifications;
    }

    @GetMapping
    public List<?> all(Principal principal) {
        AppUser actor = user(principal);
        if ("DONOR".equals(actor.getRole())) {
            return donations.findByDonorEmail(actor.getEmail());
        }
        if ("NGO".equals(actor.getRole())) {
            List<Donation> visible = new ArrayList<>(donations.findByNgoEmailIsNull());
            visible.addAll(donations.findByNgoEmail(actor.getEmail()));
            return visible;
        }
        if ("ADMIN".equals(actor.getRole())) {
            return donations.findAll();
        }
        return donations.findAll().stream()
                .map(donation -> DonationView.forDisplay(donation, false))
                .toList();
    }

    @PostMapping
    @Transactional
    public Donation add(@RequestBody Donation donation, Principal principal) {
        AppUser actor = user(principal);
        if (!"DONOR".equals(actor.getRole()) && !"ADMIN".equals(actor.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Use a donor account to record donations.");
        }
        if (donation == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Donation details are required.");
        }
        final String type;
        final String details;
        final String donorName;
        try {
            type = DonationRules.type(donation.getDonationType());
            details = DonationRules.details(donation.getItemOrAmount());
            String supplied = InputRules.clean(donation.getDonorName());
            donorName = InputRules.required("DONOR".equals(actor.getRole()) || supplied.isEmpty()
                    ? actor.getFullName() : supplied, "Donor name", 255);
        } catch (IllegalArgumentException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, invalid.getMessage());
        }

        Donation created = new Donation();
        created.setDonationType(type);
        created.setItemOrAmount(details);
        created.setDonorName(donorName);
        if ("Money".equals(type)) {
            BigDecimal amount = created.getAmount();
            if (!DonationRules.validMoney(amount)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Enter a positive monetary amount up to 999999999.99 with at most two decimals.");
            }
            created.setItemOrAmount(amount.stripTrailingZeros().toPlainString());
        }
        created.setStatus("PENDING");
        if ("DONOR".equals(actor.getRole())) {
            created.setDonorEmail(actor.getEmail());
            created.setAnonymous(donation.isAnonymous());
        }
        Donation saved = donations.save(created);
        ngoNotifications.notifyAllNgos(
                "New donation",
                "A new " + saved.getDonationType() + " donation is available for review.");
        return saved;
    }

    @PatchMapping("/{id}/claim")
    @Transactional
    public Donation claim(@PathVariable Long id, Principal principal) {
        AppUser actor = user(principal);
        if (!"NGO".equals(actor.getRole())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        Donation donation = donations.findLockedById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (donation.getNgoEmail() != null || !"APPROVED".equals(donation.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only unassigned approved donations can be claimed.");
        }
        donation.setNgoEmail(actor.getEmail());
        return donations.save(donation);
    }

    @PatchMapping("/{id}/status")
    @Transactional
    public Donation status(
            @PathVariable Long id,
            @RequestParam String status,
            Principal principal) {
        AppUser actor = user(principal);
        if (!"ADMIN".equals(actor.getRole()) && !"NGO".equals(actor.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        Donation donation = donations.findLockedById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if ("NGO".equals(actor.getRole())) {
            if (donation.getNgoEmail() != null
                    && !actor.getEmail().equals(donation.getNgoEmail())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            if (donation.getNgoEmail() == null && !"PENDING".equals(status)) {
                if (!validTransition(donation.getStatus(), status)) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT, "Invalid donation status transition.");
                }
                donation.setNgoEmail(actor.getEmail());
            }
        }
        if (!validTransition(donation.getStatus(), status)
                && !status.equals(donation.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Invalid donation status transition.");
        }
        donation.setStatus(status);
        return donations.save(donation);
    }

    private boolean validTransition(String current, String next) {
        return DonationWorkflow.transition(current,next);
    }

    private AppUser user(Principal principal) {
        return users.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
