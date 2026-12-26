package com.gabby.notification_system.dto;

import com.gabby.notification_system.enums.NotificationStatus;
import lombok.Getter;
import lombok.AllArgsConstructor;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class CreateNotificationResponseDto {

    private final UUID notificationId;
    private final NotificationStatus status;
}