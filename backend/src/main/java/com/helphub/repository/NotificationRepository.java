package com.helphub.repository;

import com.helphub.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByRecipientEmailOrderByCreatedAtDesc(String recipientEmail);
    Optional<Notification> findByIdAndRecipientEmail(Long id, String recipientEmail);
}
