package com.emergency.notification.repository;

import com.emergency.notification.model.Notification;
import com.emergency.notification.model.NotificationPriority;
import com.emergency.notification.model.NotificationStatus;
import com.emergency.notification.model.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long>,
        JpaSpecificationExecutor<Notification> {

    Page<Notification> findByRecipient(String recipient, Pageable pageable);

    Page<Notification> findByRecipientAndStatus(String recipient, NotificationStatus status, Pageable pageable);

    Page<Notification> findByRecipientAndType(String recipient, NotificationType type, Pageable pageable);

    Page<Notification> findByRecipientAndPriority(String recipient, NotificationPriority priority, Pageable pageable);

    Page<Notification> findByStatus(NotificationStatus status, Pageable pageable);

    long countByRecipientAndStatus(String recipient, NotificationStatus status);
}
