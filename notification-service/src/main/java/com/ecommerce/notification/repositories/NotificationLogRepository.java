package com.ecommerce.notification.repositories;

import com.ecommerce.notification.entities.NotificationLog;
import com.ecommerce.notification.entities.NotificationType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, UUID> {

    Optional<NotificationLog> findByEventKeyAndType(String eventKey, NotificationType type);

    List<NotificationLog> findByEventKey(String eventKey);
}
