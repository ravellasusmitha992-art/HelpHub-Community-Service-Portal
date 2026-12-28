package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.model.Donation;
import com.helphub.model.DonationPickup;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.DonationRepository;
import com.helphub.repository.DonationPickupRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/ngo/pickups")
public class NgoPickupController {
    private final AppUserRepository users;
    private final DonationRepository donations;
    private final DonationPickupRepository pickups;

    public NgoPickupController(AppUserRepository users, DonationRepository donations, DonationPickupRepository pickups) {
        this.users=users;this.donations=donations;this.pickups=pickups;
    }

    @GetMapping
    public List<DonationPickup> list(Principal principal) {
        AppUser ngo=ngo(principal);
        List<Long> ids=donations.findByNgoEmail(ngo.getEmail()).stream()
                .filter(d -> "APPROVED".equals(d.getStatus()) || "RECEIVED".equals(d.getStatus()) || "COMPLETED".equals(d.getStatus()))
                .map(Donation::getId).toList();
        return ids.isEmpty()?List.of():pickups.findByDonationIdInOrderByPreferredDateAscPreferredTimeAsc(ids);
    }

    @PatchMapping("/{donationId}/{pickupId}/collect")
    @Transactional
    public DonationPickup collect(@PathVariable Long donationId,@PathVariable Long pickupId,Principal principal) {
        AppUser ngo=ngo(principal);
        Donation donation=donations.findLockedById(donationId)
                .filter(d -> ngo.getEmail().equals(d.getNgoEmail()))
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        DonationPickup pickup=pickups.findLockedByIdAndDonationId(pickupId,donationId)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (donation.getStatus()==null || !List.of("APPROVED","RECEIVED","COMPLETED").contains(donation.getStatus()) || !"SCHEDULED".equals(pickup.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Only scheduled pickups for approved or received donations can be collected.");
        }
        pickup.setStatus("COLLECTED");
        if ("APPROVED".equals(donation.getStatus())) {
            donation.setStatus("RECEIVED");
            donations.save(donation);
        }
        return pickups.save(pickup);
    }

    private AppUser ngo(Principal principal) {
        AppUser user=users.findByEmail(principal.getName()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if(!"NGO".equals(user.getRole())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return user;
    }
}
