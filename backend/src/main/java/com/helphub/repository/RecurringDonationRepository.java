package com.helphub.repository;

import com.helphub.model.RecurringDonation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RecurringDonationRepository extends JpaRepository<RecurringDonation, Long> {
    List<RecurringDonation> findByDonorEmailOrderByCreatedAtDesc(String donorEmail);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RecurringDonation> findByIdAndDonorEmail(Long id, String donorEmail);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<RecurringDonation> findByStatusAndNextScheduledDateLessThanEqual(
            String status, LocalDate today);
}
