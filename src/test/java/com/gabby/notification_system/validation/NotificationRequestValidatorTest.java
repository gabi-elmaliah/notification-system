package com.gabby.notification_system.validation;

import com.gabby.notification_system.dto.CreateNotificationRequestDto;
import com.gabby.notification_system.dto.NotificationChannelRequestDto;
import com.gabby.notification_system.enums.ChannelType;
import com.gabby.notification_system.exception.InvalidNotificationRequestException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NotificationRequestValidatorTest {

    private final NotificationRequestValidator validator =
            new NotificationRequestValidator();

    @Test
    void shouldAcceptValidRequest() {

        // Arrange
        CreateNotificationRequestDto request = new CreateNotificationRequestDto("Order confirmed",
                        "Your order is ready",
                        List.of(new NotificationChannelRequestDto(ChannelType.EMAIL, "customer@example.com"), new NotificationChannelRequestDto(ChannelType.SMS, "+972500000000")));
        // Act & Assert
        assertDoesNotThrow(() -> validator.validate("order-123", request));
    }

    @Test
    void shouldRejectBlankIdempotencyKey() {

        // Arrange
        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto("Order confirmed", "Your order is ready",
                        List.of(new NotificationChannelRequestDto(ChannelType.EMAIL, "customer@example.com")
                        )
                );

        // Act & Assert
        assertThrows(InvalidNotificationRequestException.class,
                () -> validator.validate("", request));
    }

    @Test
    void shouldRejectNullIdempotencyKey() {

        // Arrange
        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(new NotificationChannelRequestDto(ChannelType.EMAIL, "customer@example.com"))
                );

        // Act & Assert
        assertThrows(InvalidNotificationRequestException.class,
                () -> validator.validate(null, request));
    }

    @Test
    void shouldRejectIdempotencyKeyExceedingMaxLength() {

        // Arrange
        String idempotencyKey = "a".repeat(256);

        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(new NotificationChannelRequestDto(ChannelType.EMAIL, "customer@example.com")));

        // Act & Assert
        assertThrows(InvalidNotificationRequestException.class,
                () -> validator.validate(idempotencyKey, request));
    }

    @Test
    void shouldRejectInvalidEmailRecipient() {

        // Arrange
        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(
                                new NotificationChannelRequestDto(
                                        ChannelType.EMAIL,
                                        "invalid-email"
                                )
                        )
                );

        // Act & Assert
        assertThrows(InvalidNotificationRequestException.class,
                () -> validator.validate("order-123", request));
    }

    @Test
    void shouldRejectInvalidSmsRecipient() {

        // Arrange
        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(
                                new NotificationChannelRequestDto(
                                        ChannelType.SMS,
                                        "invalid-phone"
                                )
                        )
                );

        // Act & Assert
        assertThrows(InvalidNotificationRequestException.class,
                () -> validator.validate("order-123", request));
    }

    @Test
    void shouldAcceptValidPushRecipient() {

        // Arrange
        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto("Order confirmed", "Your order is ready",
                        List.of(new NotificationChannelRequestDto(ChannelType.PUSH, "example-device-token"))
                );

        // Act & Assert
        assertDoesNotThrow(() ->
                validator.validate("order-123", request));
    }

}