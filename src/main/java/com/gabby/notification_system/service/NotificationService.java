package com.gabby.notification_system.service;

import com.gabby.notification_system.dto.CreateNotificationRequestDto;
import com.gabby.notification_system.dto.CreateNotificationResponseDto;
import com.gabby.notification_system.dto.NotificationChannelRequestDto;
import com.gabby.notification_system.entity.Client;
import com.gabby.notification_system.entity.Notification;
import com.gabby.notification_system.entity.NotificationChannel;
import com.gabby.notification_system.entity.OutboxEvent;
import com.gabby.notification_system.exception.IdempotencyConflictException;
import com.gabby.notification_system.repository.ClientRepository;
import com.gabby.notification_system.repository.NotificationChannelRepository;
import com.gabby.notification_system.repository.NotificationRepository;
import com.gabby.notification_system.repository.OutboxEventRepository;
import com.gabby.notification_system.validation.NotificationRequestValidator;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final RequestHasher requestHasher;
    private final NotificationRequestValidator notificationRequestValidator;
    private final ClientRepository clientRepository;
    private final NotificationChannelRepository notificationChannelRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final PlatformTransactionManager transactionManager;


    public CreateNotificationResponseDto createNotification(UUID clientId, String idempotencyKey, CreateNotificationRequestDto request) {

        notificationRequestValidator.validate(idempotencyKey, request);

        String requestHash = requestHasher.hash(request);

        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);

        transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        try {
            return transactionTemplate.execute(status -> createOrFindNotification(clientId, idempotencyKey, requestHash, request));
        } catch (DataIntegrityViolationException e) {
            if (!isIdempotencyConstraintViolation(e)) {
                throw e;
            }
            return transactionTemplate.execute(status -> findExistingNotification(clientId, idempotencyKey, requestHash).orElseThrow(() -> e));
        }
    }

    private Optional<CreateNotificationResponseDto> findExistingNotification(UUID clientId, String idempotencyKey, String requestHash) {

        Optional<Notification> existing = notificationRepository.findByClient_IdAndIdempotencyKey(clientId, idempotencyKey);

        if (existing.isEmpty()) {
            return Optional.empty();
        }

        Notification notification = existing.get();

        if (!notification.getRequestHash().equals(requestHash)) {
            throw new IdempotencyConflictException("Idempotency key already used with different request data");
        }

        return Optional.of(new CreateNotificationResponseDto(notification.getId(),notification.getStatus()));
    }

    private Notification createNotificationEntity(UUID clientId, String idempotencyKey, String requestHash, CreateNotificationRequestDto request) {

        Client client = clientRepository.getReferenceById(clientId);

        Notification notification = Notification.builder().client(client)
                .idempotencyKey(idempotencyKey)
                .requestHash(requestHash)
                .subject(request.getSubject())
                .message(request.getMessage())
                .build();

        return notificationRepository.saveAndFlush(notification);
    }

    private List<NotificationChannel> createNotificationChannels(Notification notification, List<NotificationChannelRequestDto> channelRequests) {

        List<NotificationChannel> channels = new ArrayList<>();

        for (NotificationChannelRequestDto channelRequest : channelRequests) {

            NotificationChannel channel = NotificationChannel.builder()
                    .notification(notification)
                    .channelType(channelRequest.getChannelType())
                    .recipient(channelRequest.getRecipient())
                    .build();

            channels.add(channel);
        }

        return notificationChannelRepository.saveAll(channels);
    }

    private void createOutboxEvents(Notification notification, List<NotificationChannel> channels) {

        List<OutboxEvent> events = new ArrayList<>();

        for (NotificationChannel channel : channels) {

            String topic = "notifications." + channel.getChannelType().name().toLowerCase(Locale.ROOT);

            OutboxEvent event = OutboxEvent.builder()
                    .notification(notification)
                    .eventType("NOTIFICATION_CHANNEL_REQUESTED")
                    .topic(topic)
                    .messageKey(channel.getId().toString())
                    .payload(Map.of("notificationId", notification.getId().toString(), "channelId", channel.getId().toString()))
                    .nextRetryAt(Instant.now())
                    .build();

            events.add(event);
        }
        outboxEventRepository.saveAll(events);
    }

    private boolean isIdempotencyConstraintViolation(Throwable exception) {

        Throwable cause = exception;

        while (cause != null) {

            if (cause instanceof ConstraintViolationException violation) {

                return "uq_notifications_client_idempotency"
                        .equals(violation.getConstraintName());
            }

            cause = cause.getCause();
        }

        return false;
    }

    private CreateNotificationResponseDto createOrFindNotification(UUID clientId, String idempotencyKey, String requestHash, CreateNotificationRequestDto request) {

        Optional<CreateNotificationResponseDto> existing = findExistingNotification(clientId, idempotencyKey, requestHash);

        if (existing.isPresent()) {
            return existing.get();
        }

        Notification notification = createNotificationEntity(clientId, idempotencyKey, requestHash, request);

        List<NotificationChannel> channels = createNotificationChannels(
                notification, request.getChannels());

        createOutboxEvents(notification, channels);

        return new CreateNotificationResponseDto(notification.getId(), notification.getStatus());
    }


}