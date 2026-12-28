package com.helphub.repository;

import com.helphub.model.Donation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface DonationRepository extends JpaRepository<Donation, Long> {
    List<Donation> findByDonorEmail(String donorEmail);
    List<Donation> findByNgoEmailIsNull();
    List<Donation> findByNgoEmail(String ngoEmail);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select donation from Donation donation where donation.id = :id")
    java.util.Optional<Donation> findLockedById(@Param("id") Long id);
}
