package com.gabby.notification_system.service;

import com.gabby.notification_system.dto.CreateNotificationRequestDto;
import com.gabby.notification_system.dto.NotificationChannelRequestDto;
import com.gabby.notification_system.enums.ChannelType;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class RequestHasherTest {

    private final RequestHasher requestHasher = new RequestHasher();

    @Test
    void shouldGenerateSameHashForIdenticalRequests() {

        // Arrange
        CreateNotificationRequestDto request1 = new CreateNotificationRequestDto("Order confirmed", "Your order is ready",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.EMAIL,
                                "customer@example.com"))
                );

        CreateNotificationRequestDto request2 =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.EMAIL,
                                "customer@example.com"))
                );

        // Act
        String hash1 = requestHasher.hash(request1);
        String hash2 = requestHasher.hash(request2);

        // Assert
        assertEquals(hash1, hash2);
    }

    @Test
    void shouldGenerateDifferentHashesForDifferentMessages() {

        // Arrange
        CreateNotificationRequestDto request1 =
                new CreateNotificationRequestDto(
                        "Order update",
                        "Your order is confirmed",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.EMAIL,
                                "customer@example.com"))
                );

        CreateNotificationRequestDto request2 =
                new CreateNotificationRequestDto(
                        "Order update",
                        "Your order is cancelled",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.EMAIL,
                                "customer@example.com"))
                );

        // Act
        String hash1 = requestHasher.hash(request1);
        String hash2 = requestHasher.hash(request2);

        // Assert
        assertNotEquals(hash1, hash2);
    }

    @Test
    void shouldGenerateDifferentHashesForDifferentRecipients() {

        // Arrange
        CreateNotificationRequestDto request1 =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.EMAIL,
                                "customer1@example.com"))
                );

        CreateNotificationRequestDto request2 =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.EMAIL,
                                "customer2@example.com"))
                );

        // Act
        String hash1 = requestHasher.hash(request1);
        String hash2 = requestHasher.hash(request2);

        // Assert
        assertNotEquals(hash1, hash2);
    }

    @Test
    void shouldGenerateDifferentHashesForDifferentChannelTypes() {

        // Arrange
        CreateNotificationRequestDto request1 =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.EMAIL,
                                "customer@example.com"))
                );

        CreateNotificationRequestDto request2 =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.PUSH,
                                "customer@example.com"))
                );

        // Act
        String hash1 = requestHasher.hash(request1);
        String hash2 = requestHasher.hash(request2);

        // Assert
        assertNotEquals(hash1, hash2);
    }

    @Test
    void shouldGenerateValidSha256Hash() {

        // Arrange
        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.EMAIL,
                                "customer@example.com"))
                );

        // Act
        String hash = requestHasher.hash(request);

        // Assert
        assertEquals(64, hash.length());
        assertTrue(hash.matches("[0-9a-f]{64}"));
    }

}