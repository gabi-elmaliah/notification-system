package com.gabby.notification_system.validation;

import com.gabby.notification_system.dto.CreateNotificationRequestDto;
import com.gabby.notification_system.dto.NotificationChannelRequestDto;
import com.gabby.notification_system.exception.InvalidNotificationRequestException;

import org.springframework.stereotype.Component;

@Component
public class NotificationRequestValidator {

    public void validate(String idempotencyKey, CreateNotificationRequestDto request) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new InvalidNotificationRequestException("Idempotency key is required");
        }

        if (idempotencyKey.length() > 255) {
            throw new InvalidNotificationRequestException("Idempotency key is too long");
        }

        for (NotificationChannelRequestDto channel : request.getChannels()) {
            validateRecipient(channel);
        }
    }

    private void validateRecipient(NotificationChannelRequestDto channel) {

        String recipient = channel.getRecipient();

        boolean valid = switch (channel.getChannelType()) {

            case EMAIL -> recipient.matches(
                    "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

            case SMS -> recipient.matches(
                    "^\\+[1-9]\\d{1,14}$");

            case PUSH -> true;
        };

        if (!valid) {
            throw new InvalidNotificationRequestException(
                    "Invalid recipient for channel: " + channel.getChannelType());
        }
    }
}