package com.gabby.notification_system.repository;

import com.gabby.notification_system.entity.WebhookAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface WebhookAttemptRepository extends JpaRepository<WebhookAttempt, UUID> {
}
