package com.helphub.controller;

import com.helphub.dto.CampaignContributionRequest;
import com.helphub.dto.DonationPickupRequest;
import com.helphub.model.AppUser;
import com.helphub.model.Campaign;
import com.helphub.model.Donation;
import com.helphub.model.DonationPickup;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.CampaignRepository;
import com.helphub.repository.DonationPickupRepository;
import com.helphub.repository.DonationRepository;
import com.helphub.service.NgoNotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/donor")
@CrossOrigin(origins = "http://localhost:5173")
public class DonorFeatureController {

    private final AppUserRepository users;
    private final CampaignRepository campaigns;
    private final DonationRepository donations;
    private final DonationPickupRepository pickups;
    private final NgoNotificationService ngoNotifications;

    public DonorFeatureController(
            AppUserRepository users,
            CampaignRepository campaigns,
            DonationRepository donations,
            DonationPickupRepository pickups,
            NgoNotificationService ngoNotifications) {
        this.users = users;
        this.campaigns = campaigns;
        this.donations = donations;
        this.pickups = pickups;
        this.ngoNotifications = ngoNotifications;
    }

    @GetMapping("/campaigns")
    public List<Campaign> activeCampaigns(Principal principal) {
        requireDonor(principal);
        LocalDate today = LocalDate.now();
        return campaigns
                .findByStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateAsc(
                        "ACTIVE", today, today);
    }

    @PostMapping("/campaigns/{campaignId}/contributions")
    @Transactional
    public Donation contribute(
            @PathVariable Long campaignId,
            @RequestBody CampaignContributionRequest contribution,
            Principal principal) {
        AppUser donor = requireDonor(principal);
        if (contribution == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A contribution amount is required.");
        }
        Campaign campaign = campaigns.findById(campaignId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        LocalDate today = LocalDate.now();
        if (!"ACTIVE".equals(campaign.getStatus())
                || campaign.getStartDate().isAfter(today)
                || campaign.getEndDate().isBefore(today)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This campaign is not active.");
        }
        BigDecimal amount = contribution.amount();
        if (amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0
                || amount.stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Enter a positive contribution amount with up to 2 decimals.");
        }

        Donation donation = new Donation();
        donation.setDonorName(donor.getFullName());
        donation.setDonorEmail(donor.getEmail());
        donation.setDonationType("Money");
        donation.setItemOrAmount(amount.toPlainString());
        donation.setNgoEmail(campaign.getCreatedByNgoEmail());
        donation.setCampaignId(campaign.getId());
        donation.setAnonymous(contribution.anonymous());
        donation.setStatus("PENDING");
        Donation saved = donations.save(donation);
        ngoNotifications.notifyNgo(
                campaign.getCreatedByNgoEmail(),
                "Campaign contribution",
                "A donor submitted a contribution for campaign \"" + campaign.getTitle() + "\".");
        return saved;
    }

    @GetMapping("/pickups")
    public List<DonationPickup> pickups(Principal principal) {
        AppUser donor = requireDonor(principal);
        return pickups.findByDonorEmailOrderByPreferredDateAscPreferredTimeAsc(donor.getEmail());
    }

    @PostMapping("/donations/{donationId}/pickup")
    @Transactional
    public DonationPickup schedulePickup(
            @PathVariable Long donationId,
            @RequestBody DonationPickupRequest pickupRequest,
            Principal principal) {
        AppUser donor = requireDonor(principal);
        if (pickupRequest == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pickup details are required.");
        }
        Donation donation = donations.findLockedById(donationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!donor.getEmail().equals(donation.getDonorEmail())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if ("Money".equalsIgnoreCase(donation.getDonationType())
                || !("PENDING".equals(donation.getStatus())
                || "APPROVED".equals(donation.getStatus()))) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Pickup can be scheduled only for an unfulfilled item donation.");
        }
        if (pickups.existsByDonationIdAndStatus(donationId, "SCHEDULED")) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "A pickup is already scheduled for this donation.");
        }
        if (pickupRequest.address() == null
                || pickupRequest.address().isBlank()
                || pickupRequest.address().length() > 500
                || pickupRequest.preferredDate() == null
                || pickupRequest.preferredTime() == null
                || pickupRequest.preferredDate().isBefore(LocalDate.now())
                || (pickupRequest.preferredDate().isEqual(LocalDate.now())
                && !LocalDateTime.of(pickupRequest.preferredDate(), pickupRequest.preferredTime())
                .isAfter(LocalDateTime.now()))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Enter a pickup address and a future date and time.");
        }
        DonationPickup pickup = new DonationPickup();
        pickup.setDonationId(donationId);
        pickup.setDonorEmail(donor.getEmail());
        pickup.setAddress(pickupRequest.address().trim());
        pickup.setPreferredDate(pickupRequest.preferredDate());
        pickup.setPreferredTime(pickupRequest.preferredTime());
        return pickups.save(pickup);
    }

    @PatchMapping("/pickups/{pickupId}/cancel")
    @Transactional
    public DonationPickup cancelPickup(@PathVariable Long pickupId, Principal principal) {
        AppUser donor = requireDonor(principal);
        DonationPickup pickup = pickups.findById(pickupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!donor.getEmail().equals(pickup.getDonorEmail())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!"SCHEDULED".equals(pickup.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Only scheduled pickups can be cancelled.");
        }
        pickup.setStatus("CANCELLED");
        return pickups.save(pickup);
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
