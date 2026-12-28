package com.helphub.repository;

import com.helphub.model.Campaign;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.time.LocalDate;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Campaign> findByCreatedByNgoEmailOrderByStartDateDesc(String createdByNgoEmail);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Campaign> findByIdAndCreatedByNgoEmail(Long id, String createdByNgoEmail);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select campaign from Campaign campaign where campaign.id = :id")
    Optional<Campaign> findLockedById(@Param("id") Long id);

    List<Campaign> findByStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateAsc(
            List<String> statuses, LocalDate startDate, LocalDate endDate);
    List<Campaign> findByStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateAsc(
            String status, LocalDate startDate, LocalDate endDate);
}
