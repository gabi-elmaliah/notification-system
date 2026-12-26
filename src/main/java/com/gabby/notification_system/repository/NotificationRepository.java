package com.gabby.notification_system.repository;

import com.gabby.notification_system.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Optional<Notification> findByClient_IdAndIdempotencyKey(UUID clientId, String idempotencyKey);
}
