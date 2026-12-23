package com.gabby.notification_system.repository;

import com.gabby.notification_system.entity.NotificationChannel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface NotificationChannelRepository extends JpaRepository<NotificationChannel, UUID> {
}
