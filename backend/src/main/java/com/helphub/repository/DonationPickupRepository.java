package com.helphub.repository;

import com.helphub.model.DonationPickup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.List;

public interface DonationPickupRepository extends JpaRepository<DonationPickup, Long> {
    List<DonationPickup> findByDonorEmailOrderByPreferredDateAscPreferredTimeAsc(String donorEmail);
    boolean existsByDonationIdAndStatus(Long donationId, String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DonationPickup> findByIdAndDonorEmail(Long id, String donorEmail);
}
