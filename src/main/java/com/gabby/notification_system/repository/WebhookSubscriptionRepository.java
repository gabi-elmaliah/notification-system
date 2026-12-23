package com.gabby.notification_system.repository;

import com.gabby.notification_system.entity.WebhookSubscription;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface WebhookSubscriptionRepository extends JpaRepository<WebhookSubscription, UUID> {
}
