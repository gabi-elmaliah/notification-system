package com.gabby.notification_system.service;

import com.gabby.notification_system.dto.CreateNotificationRequestDto;
import com.gabby.notification_system.dto.CreateNotificationResponseDto;
import com.gabby.notification_system.dto.NotificationChannelRequestDto;
import com.gabby.notification_system.entity.Client;
import com.gabby.notification_system.entity.Notification;
import com.gabby.notification_system.entity.NotificationChannel;
import com.gabby.notification_system.entity.OutboxEvent;
import com.gabby.notification_system.enums.ChannelType;
import com.gabby.notification_system.enums.NotificationStatus;
import com.gabby.notification_system.exception.IdempotencyConflictException;
import com.gabby.notification_system.exception.InvalidNotificationRequestException;
import com.gabby.notification_system.repository.*;
import com.gabby.notification_system.validation.NotificationRequestValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.hibernate.exception.ConstraintViolationException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private RequestHasher requestHasher;

    @Mock
    private NotificationRequestValidator notificationRequestValidator;

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private NotificationChannelRepository notificationChannelRepository;

    @Mock
    private OutboxEventRepository outboxEventRepository;

    @Mock
    private PlatformTransactionManager transactionManager;

    @InjectMocks
    private NotificationService notificationService;

    @Captor
    private ArgumentCaptor<List<OutboxEvent>> outboxEventsCaptor;

    @Test
    void shouldReturnExistingNotificationForIdenticalRequest() {

        // Arrange
        UUID clientId = UUID.randomUUID();
        UUID notificationId = UUID.randomUUID();

        String idempotencyKey = "order-123";
        String requestHash = "test-hash";

        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.EMAIL,
                                "customer@example.com"))
                );

        Notification existingNotification = Notification.builder()
                .id(notificationId)
                .requestHash(requestHash)
                .status(NotificationStatus.PENDING)
                .build();

        when(requestHasher.hash(request))
                .thenReturn(requestHash);

        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());

        when(notificationRepository.findByClient_IdAndIdempotencyKey(clientId, idempotencyKey))
                .thenReturn(Optional.of(existingNotification));

        // Act
        CreateNotificationResponseDto response =
                notificationService.createNotification(clientId, idempotencyKey, request);

        // Assert
        assertEquals(notificationId, response.getNotificationId());
        assertEquals(NotificationStatus.PENDING, response.getStatus());

        verify(notificationRepository, never())
                .saveAndFlush(any(Notification.class));

        verifyNoInteractions(clientRepository, notificationChannelRepository, outboxEventRepository);
    }

    @Test
    void shouldRejectSameIdempotencyKeyWithDifferentRequestHash() {

        // Arrange
        UUID clientId = UUID.randomUUID();

        String idempotencyKey = "order-123";
        String originalHash = "original-hash";
        String newHash = "new-hash";

        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto("Order cancelled", "Your order has been cancelled", List.of(new NotificationChannelRequestDto(ChannelType.EMAIL, "customer@example.com"))
                );

        Notification existingNotification = Notification.builder()
                .id(UUID.randomUUID())
                .requestHash(originalHash)
                .status(NotificationStatus.PENDING)
                .build();

        when(requestHasher.hash(request))
                .thenReturn(newHash);

        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());

        when(notificationRepository.findByClient_IdAndIdempotencyKey(
                clientId, idempotencyKey))
                .thenReturn(Optional.of(existingNotification));

        // Act & Assert
        assertThrows(IdempotencyConflictException.class,
                () -> notificationService.createNotification(
                        clientId, idempotencyKey, request));

        verify(notificationRepository, never())
                .saveAndFlush(any(Notification.class));

        verifyNoInteractions(
                clientRepository,
                notificationChannelRepository,
                outboxEventRepository
        );
    }

    @Test
    void shouldCreateNewNotification() {

        // Arrange
        UUID clientId = UUID.randomUUID();
        UUID notificationId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();

        String idempotencyKey = "order-123";
        String requestHash = "test-hash";

        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.EMAIL,
                                "customer@example.com"))
                );

        Client client = mock(Client.class);

        when(requestHasher.hash(request))
                .thenReturn(requestHash);

        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());

        when(notificationRepository.findByClient_IdAndIdempotencyKey(
                clientId, idempotencyKey))
                .thenReturn(Optional.empty());

        when(clientRepository.getReferenceById(clientId))
                .thenReturn(client);

        when(notificationRepository.saveAndFlush(any(Notification.class)))
                .thenAnswer(invocation -> {
                    Notification notification = invocation.getArgument(0);
                    notification.setId(notificationId);
                    return notification;
                });

        when(notificationChannelRepository.saveAll(anyList()))
                .thenAnswer(invocation -> {
                    List<NotificationChannel> channels =
                            invocation.getArgument(0);

                    channels.get(0).setId(channelId);
                    return channels;
                });

        // Act
        CreateNotificationResponseDto response =
                notificationService.createNotification(
                        clientId, idempotencyKey, request);

        // Assert
        assertEquals(notificationId, response.getNotificationId());
        assertEquals(NotificationStatus.PENDING, response.getStatus());

        verify(notificationRepository).saveAndFlush(any(Notification.class));
        verify(notificationChannelRepository).saveAll(anyList());
        verify(outboxEventRepository).saveAll(outboxEventsCaptor.capture());

        List<OutboxEvent> events = outboxEventsCaptor.getValue();

        assertEquals(1, events.size());
        assertEquals("notifications.email", events.get(0).getTopic());
        assertEquals(channelId.toString(), events.get(0).getMessageKey());
    }

    @Test
    void shouldRejectInvalidRequest() {

        // Arrange
        UUID clientId = UUID.randomUUID();
        String idempotencyKey = "";

        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto("Order confirmed", "Your order is ready",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.EMAIL,
                                "customer@example.com"))
                );

        doThrow(new InvalidNotificationRequestException(
                "Idempotency key is required"))
                .when(notificationRequestValidator)
                .validate(idempotencyKey, request);

        // Act & Assert
        assertThrows(InvalidNotificationRequestException.class,
                () -> notificationService.createNotification(clientId, idempotencyKey, request));
        verifyNoInteractions(requestHasher, transactionManager, notificationRepository, clientRepository, notificationChannelRepository, outboxEventRepository);
    }

    @Test
    void shouldRecoverFromConcurrentIdempotencyConflict() {

        // Arrange
        UUID clientId = UUID.randomUUID();
        UUID notificationId = UUID.randomUUID();

        String idempotencyKey = "order-123";
        String requestHash = "test-hash";

        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.EMAIL,
                                "customer@example.com"))
                );

        Notification existingNotification = Notification.builder()
                .id(notificationId)
                .requestHash(requestHash)
                .status(NotificationStatus.PENDING)
                .build();

        SimpleTransactionStatus firstTransaction = new SimpleTransactionStatus();

        SimpleTransactionStatus secondTransaction = new SimpleTransactionStatus();

        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(firstTransaction, secondTransaction);

        when(requestHasher.hash(request))
                .thenReturn(requestHash);

        when(notificationRepository.findByClient_IdAndIdempotencyKey(clientId, idempotencyKey)).thenReturn(Optional.empty(),
                Optional.of(existingNotification)
                );

        when(clientRepository.getReferenceById(clientId))
                .thenReturn(mock(Client.class));

        ConstraintViolationException violation =
                mock(ConstraintViolationException.class);

        when(violation.getConstraintName())
                .thenReturn("uq_notifications_client_idempotency");

        when(notificationRepository.saveAndFlush(any(Notification.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Duplicate idempotency key", violation));

        // Act
        CreateNotificationResponseDto response =
                notificationService.createNotification(
                        clientId, idempotencyKey, request);

        // Assert
        assertEquals(notificationId, response.getNotificationId());

        verify(transactionManager).rollback(firstTransaction);
        verify(transactionManager).commit(secondTransaction);

        verifyNoInteractions(
                notificationChannelRepository,
                outboxEventRepository
        );
    }

    @Test
    void shouldPropagateUnrelatedDatabaseException() {

        // Arrange
        UUID clientId = UUID.randomUUID();
        String idempotencyKey = "order-123";
        String requestHash = "test-hash";

        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.EMAIL,
                                "customer@example.com"))
                );

        SimpleTransactionStatus transaction = new SimpleTransactionStatus();

        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(transaction);

        when(requestHasher.hash(request))
                .thenReturn(requestHash);

        when(notificationRepository.findByClient_IdAndIdempotencyKey(
                clientId, idempotencyKey))
                .thenReturn(Optional.empty());

        when(clientRepository.getReferenceById(clientId))
                .thenReturn(mock(Client.class));

        ConstraintViolationException violation =
                mock(ConstraintViolationException.class);

        when(violation.getConstraintName())
                .thenReturn("fk_notifications_client");

        DataIntegrityViolationException databaseException =
                new DataIntegrityViolationException(
                        "Foreign key violation", violation);

        when(notificationRepository.saveAndFlush(any(Notification.class)))
                .thenThrow(databaseException);

        // Act & Assert
        DataIntegrityViolationException result =
                assertThrows(DataIntegrityViolationException.class,
                        () -> notificationService.createNotification(
                                clientId, idempotencyKey, request));

        assertSame(databaseException, result);

        verify(transactionManager).rollback(transaction);

        verify(transactionManager, times(1))
                .getTransaction(any(TransactionDefinition.class));

        verifyNoInteractions(
                notificationChannelRepository,
                outboxEventRepository
        );
    }


}