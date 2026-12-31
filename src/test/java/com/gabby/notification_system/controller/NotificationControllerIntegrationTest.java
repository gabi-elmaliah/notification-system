package com.gabby.notification_system.controller;

import com.gabby.notification_system.config.SecurityConfig;
import com.gabby.notification_system.dto.CreateNotificationRequestDto;
import com.gabby.notification_system.dto.CreateNotificationResponseDto;
import com.gabby.notification_system.enums.NotificationStatus;
import com.gabby.notification_system.exception.IdempotencyConflictException;
import com.gabby.notification_system.security.ApiKeyAuthenticationService;
import com.gabby.notification_system.service.NotificationService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(NotificationController.class)
@Import(SecurityConfig.class)
class NotificationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ApiKeyAuthenticationService authenticationService;

    @MockitoBean
    private NotificationService notificationService;

    @Test
    void shouldAcceptValidNotificationRequest() throws Exception {

        // Arrange
        UUID clientId = UUID.randomUUID();
        UUID notificationId = UUID.randomUUID();

        String apiKey = "valid-api-key";
        String idempotencyKey = "order-123";

        when(authenticationService.authenticate(apiKey))
                .thenReturn(clientId);

        when(notificationService.createNotification(
                eq(clientId),
                eq(idempotencyKey),
                any(CreateNotificationRequestDto.class)))
                .thenReturn(new CreateNotificationResponseDto(
                        notificationId,
                        NotificationStatus.PENDING
                ));

        // Act & Assert
        mockMvc.perform(post("/api/notifications")
                        .header("Authorization", "Bearer " + apiKey)
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "subject": "Order confirmed",
                            "message": "Your order is ready",
                            "channels": [
                                {
                                    "channelType": "EMAIL",
                                    "recipient": "customer@example.com"
                                }
                            ]
                        }
                        """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.notificationId")
                        .value(notificationId.toString()))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }
    @Test
    void shouldRejectInvalidNotificationRequest() throws Exception {

        // Arrange
        UUID clientId = UUID.randomUUID();

        when(authenticationService.authenticate("valid-api-key"))
                .thenReturn(clientId);

        // Act & Assert
        mockMvc.perform(post("/api/notifications")
                        .header("Authorization", "Bearer valid-api-key")
                        .header("Idempotency-Key", "order-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                        "subject": "Order confirmed",
                        "message": "",
                        "channels": [
                            {
                                "channelType": "EMAIL",
                                "recipient": "customer@example.com"
                            }
                        ]
                    }
                    """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(notificationService);
    }

    @Test
    void shouldReturnConflictForIdempotencyConflict() throws Exception {

        // Arrange
        UUID clientId = UUID.randomUUID();

        when(authenticationService.authenticate("valid-api-key"))
                .thenReturn(clientId);

        when(notificationService.createNotification(
                eq(clientId),
                eq("order-123"),
                any(CreateNotificationRequestDto.class)))
                .thenThrow(new IdempotencyConflictException(
                        "Idempotency key already used with different request data"));

        // Act & Assert
        mockMvc.perform(post("/api/notifications")
                        .header("Authorization", "Bearer valid-api-key")
                        .header("Idempotency-Key", "order-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                        "subject": "Order cancelled",
                        "message": "Your order has been cancelled",
                        "channels": [
                            {
                                "channelType": "EMAIL",
                                "recipient": "customer@example.com"
                            }
                        ]
                    }
                    """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_CONFLICT"));
    }
}