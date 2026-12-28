package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.model.Donation;
import com.helphub.dto.DonationView;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.DonationRepository;
import com.helphub.service.NgoNotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/donations")
@CrossOrigin(origins = "http://localhost:5173")
public class DonationController {

    private static final Set<String> DONATION_TYPES =
            Set.of("Food", "Clothes", "Money", "Medical supplies", "Books");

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
        String type = donation.getDonationType() == null
                ? ""
                : donation.getDonationType().trim();
        String details = donation.getItemOrAmount() == null
                ? ""
                : donation.getItemOrAmount().trim();
        if (!DONATION_TYPES.contains(type) || details.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Choose a supported donation type and enter its details.");
        }
        boolean anonymous = donation.isAnonymous();
        donation.setDonationType(type);
        donation.setItemOrAmount(details);
        donation.setStatus("PENDING");
        donation.setNgoEmail(null);
        donation.setDonorEmail(null);
        donation.setCampaignId(null);
        donation.setAnonymous(false);
        if ("DONOR".equals(actor.getRole())) {
            donation.setDonorEmail(actor.getEmail());
            donation.setDonorName(actor.getFullName());
            donation.setAnonymous(anonymous);
            if ("Money".equals(type)
                    && (donation.getAmount() == null
                    || donation.getAmount().compareTo(BigDecimal.ZERO) <= 0)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Enter a valid positive monetary amount.");
            }
        }
        Donation saved = donations.save(donation);
        ngoNotifications.notifyAllNgos(
                "New donation",
                "A new " + saved.getDonationType() + " donation is available for review.");
        return saved;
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
        Donation donation = "NGO".equals(actor.getRole())
                ? donations.findLockedById(id)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND))
                : donations.findById(id)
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
        return (current == null || "PENDING".equals(current)) && "APPROVED".equals(next)
                || "APPROVED".equals(current) && "RECEIVED".equals(next)
                || "RECEIVED".equals(current) && "COMPLETED".equals(next);
    }

    private AppUser user(Principal principal) {
        return users.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
