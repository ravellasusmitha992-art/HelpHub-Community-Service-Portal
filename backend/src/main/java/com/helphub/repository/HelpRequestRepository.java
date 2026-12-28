package com.helphub.repository;

import com.helphub.model.HelpRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface HelpRequestRepository extends JpaRepository<HelpRequest, Long> {
    List<HelpRequest> findByRequesterEmail(String requesterEmail);
    List<HelpRequest> findByStatusAndManagedByNgoEmailIsNull(String status);
    List<HelpRequest> findByManagedByNgoEmail(String managedByNgoEmail);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from HelpRequest request where request.id = :id")
    java.util.Optional<HelpRequest> findLockedById(@Param("id") Long id);
}
