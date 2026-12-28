package com.helphub.repository;

import com.helphub.model.VolunteerTask;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface VolunteerTaskRepository extends JpaRepository<VolunteerTask, Long> {
    List<VolunteerTask> findByStatusAndVolunteerEmailIsNull(String status);
    List<VolunteerTask> findByVolunteerEmail(String volunteerEmail);
    List<VolunteerTask> findByVolunteerNameAndVolunteerEmailIsNull(String volunteerName);
    List<VolunteerTask> findByStatusAndAssignedNgoEmailIsNull(String status);
    List<VolunteerTask> findByStatusAndVolunteerEmailIsNullAndAssignedNgoEmailIsNull(String status);
    List<VolunteerTask> findByAssignedNgoEmail(String assignedNgoEmail);
    boolean existsByHelpRequestId(Long helpRequestId);
    boolean existsByVolunteerEmailAndStatusIn(String volunteerEmail, List<String> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select task from VolunteerTask task where task.id = :id")
    Optional<VolunteerTask> findLockedById(@Param("id") Long id);
}
