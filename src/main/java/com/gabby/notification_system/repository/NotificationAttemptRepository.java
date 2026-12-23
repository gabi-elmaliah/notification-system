package com.gabby.notification_system.repository;

import com.gabby.notification_system.entity.NotificationAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface NotificationAttemptRepository extends JpaRepository<NotificationAttempt, UUID> {
}
