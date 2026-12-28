package com.helphub.repository;

import com.helphub.model.Campaign;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.time.LocalDate;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {
    List<Campaign> findByCreatedByNgoEmailOrderByStartDateDesc(String createdByNgoEmail);
    Optional<Campaign> findByIdAndCreatedByNgoEmail(Long id, String createdByNgoEmail);
    List<Campaign> findByStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateAsc(
            String status, LocalDate startDate, LocalDate endDate);
}
