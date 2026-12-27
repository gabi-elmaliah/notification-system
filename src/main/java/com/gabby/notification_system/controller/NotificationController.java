package com.gabby.notification_system.controller;

import com.gabby.notification_system.dto.CreateNotificationRequestDto;
import com.gabby.notification_system.dto.CreateNotificationResponseDto;
import com.gabby.notification_system.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping
    public ResponseEntity<CreateNotificationResponseDto> createNotification(@AuthenticationPrincipal UUID clientId, @RequestHeader("Idempotency-Key") String idempotencyKey, @Valid @RequestBody CreateNotificationRequestDto request) {

        CreateNotificationResponseDto response = notificationService.createNotification(clientId, idempotencyKey, request);
        return ResponseEntity.accepted().body(response);
    }
}}
