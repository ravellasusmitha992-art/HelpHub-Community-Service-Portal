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
import com.helphub.validation.DonationRules;
import com.helphub.validation.CampaignWindow;
import com.helphub.validation.PickupInput;
import com.helphub.validation.DonationWorkflow;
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
                .findByStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateAsc(
                        List.of("ACTIVE","UPCOMING"), today, today);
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
        Campaign campaign = campaigns.findLockedById(campaignId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        LocalDate today = LocalDate.now();
        if (!CampaignWindow.isOpen(campaign.getStatus(),campaign.getStartDate(),campaign.getEndDate(),today)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This campaign is not active.");
        }
        BigDecimal amount = contribution.amount();
        if (!DonationRules.validMoney(amount)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Enter a positive contribution amount up to 999999999.99 with at most two decimals.");
        }

        Donation donation = new Donation();
        donation.setDonorName(donor.getFullName());
        donation.setDonorEmail(donor.getEmail());
        donation.setDonationType("Money");
        donation.setItemOrAmount(amount.setScale(2).toPlainString());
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

    @PatchMapping("/donations/{id}/withdraw")
    @Transactional
    public Donation withdraw(@PathVariable Long id, Principal principal) {
        AppUser donor=requireDonor(principal);
        Donation donation=donations.findLockedById(id)
            .filter(d -> donor.getEmail().equals(d.getDonorEmail()))
            .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        if(!DonationWorkflow.canWithdraw(donation.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Only pending donations can be withdrawn.");
        }
        if(pickups.existsByDonationIdAndStatus(id,"SCHEDULED")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Cancel the scheduled pickup before withdrawing this donation.");
        }
        donation.setStatus("CANCELLED");
        return donations.save(donation);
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
        PickupInput input = pickupInput(pickupRequest);
        DonationPickup pickup = new DonationPickup();
        pickup.setDonationId(donationId);
        pickup.setDonorEmail(donor.getEmail());
        pickup.setAddress(input.address());
        pickup.setPreferredDate(input.date());
        pickup.setPreferredTime(input.time());
        return pickups.save(pickup);
    }

    @PatchMapping("/pickups/{pickupId}/cancel")
    @Transactional
    public DonationPickup cancelPickup(@PathVariable Long pickupId, Principal principal) {
        AppUser donor = requireDonor(principal);
        DonationPickup pickup = ownedPickup(pickupId, donor);
        if (!"SCHEDULED".equals(pickup.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Only scheduled pickups can be cancelled.");
        }
        pickup.setStatus("CANCELLED");
        return pickups.save(pickup);
    }

    @PatchMapping("/pickups/{pickupId}/reschedule")
    @Transactional
    public DonationPickup reschedulePickup(@PathVariable Long pickupId,
            @RequestBody DonationPickupRequest request, Principal principal) {
        AppUser donor = requireDonor(principal);
        DonationPickup pickup = ownedPickup(pickupId, donor);
        if (!"SCHEDULED".equals(pickup.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only scheduled pickups can be changed.");
        }
        PickupInput input = pickupInput(request);
        pickup.setAddress(input.address());
        pickup.setPreferredDate(input.date());
        pickup.setPreferredTime(input.time());
        return pickups.save(pickup);
    }

    private DonationPickup ownedPickup(Long id, AppUser donor) {
        return pickups.findByIdAndDonorEmail(id, donor.getEmail())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private PickupInput pickupInput(DonationPickupRequest request) {
        if (request == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pickup details are required.");
        try {
            return PickupInput.from(request.address(), request.preferredDate(), request.preferredTime(), LocalDateTime.now());
        } catch (IllegalArgumentException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, invalid.getMessage());
        }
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
