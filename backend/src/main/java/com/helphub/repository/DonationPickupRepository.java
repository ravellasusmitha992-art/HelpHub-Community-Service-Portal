package com.helphub.repository;

import com.helphub.model.DonationPickup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DonationPickupRepository extends JpaRepository<DonationPickup, Long> {
    List<DonationPickup> findByDonorEmailOrderByPreferredDateAscPreferredTimeAsc(String donorEmail);
    boolean existsByDonationIdAndStatus(Long donationId, String status);

    List<DonationPickup> findByDonationIdInOrderByPreferredDateAscPreferredTimeAsc(List<Long> donationIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from DonationPickup p where p.id = :id and p.donationId = :donationId")
    Optional<DonationPickup> findLockedByIdAndDonationId(@Param("id") Long id, @Param("donationId") Long donationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DonationPickup> findByIdAndDonorEmail(Long id, String donorEmail);
}
