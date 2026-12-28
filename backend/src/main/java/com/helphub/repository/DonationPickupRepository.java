package com.helphub.repository;

import com.helphub.model.DonationPickup;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DonationPickupRepository extends JpaRepository<DonationPickup, Long> {
    List<DonationPickup> findByDonorEmailOrderByPreferredDateAscPreferredTimeAsc(String donorEmail);
    boolean existsByDonationIdAndStatus(Long donationId, String status);
}
