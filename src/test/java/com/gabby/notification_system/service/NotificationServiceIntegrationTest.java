package com.gabby.notification_system.service;

import com.gabby.notification_system.config.PostgresTestConfig;
import com.gabby.notification_system.dto.CreateNotificationRequestDto;
import com.gabby.notification_system.dto.CreateNotificationResponseDto;
import com.gabby.notification_system.dto.NotificationChannelRequestDto;
import com.gabby.notification_system.entity.Client;
import com.gabby.notification_system.enums.ChannelType;
import com.gabby.notification_system.enums.ClientStatus;
import com.gabby.notification_system.enums.NotificationStatus;
import com.gabby.notification_system.repository.ClientRepository;
import com.gabby.notification_system.repository.NotificationRepository;
import java.util.concurrent.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import com.gabby.notification_system.repository.NotificationChannelRepository;
import com.gabby.notification_system.repository.OutboxEventRepository;
import com.gabby.notification_system.entity.OutboxEvent;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.mockito.ArgumentCaptor;

import static org.mockito.Mockito.*;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(PostgresTestConfig.class)
class NotificationServiceIntegrationTest {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationChannelRepository notificationChannelRepository;

    @MockitoSpyBean
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldPersistNotificationChannelsAndOutboxEvents() {

        // Arrange
        Client client = clientRepository.saveAndFlush(
                Client.builder()
                        .name("Test client " + UUID.randomUUID())
                        .status(ClientStatus.ACTIVE)
                        .build()
        );

        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(
                                new NotificationChannelRequestDto(
                                        ChannelType.EMAIL,
                                        "customer@example.com"),
                                new NotificationChannelRequestDto(
                                        ChannelType.SMS,
                                        "+972500000000")
                        )
                );

        // Act
        CreateNotificationResponseDto response =
                notificationService.createNotification(
                        client.getId(), "order-123", request);

        UUID notificationId = response.getNotificationId();

        // Assert
        assertEquals(NotificationStatus.PENDING, response.getStatus());

        assertTrue(notificationRepository.findById(notificationId).isPresent());

        Long channelCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM notification_channels WHERE notification_id = ?",
                Long.class,
                notificationId
        );

        Long outboxCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM outbox_events WHERE notification_id = ?",
                Long.class,
                notificationId
        );

        assertEquals(2L, channelCount);
        assertEquals(2L, outboxCount);
    }

    @Test
    void shouldRollbackWhenOutboxCreationFails() {

        // Arrange
        Client client = clientRepository.saveAndFlush(
                Client.builder()
                        .name("Test client " + UUID.randomUUID())
                        .status(ClientStatus.ACTIVE)
                        .build()
        );

        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.EMAIL,
                                "customer@example.com"))
                );

        doAnswer(invocation -> {
            notificationChannelRepository.flush();
            throw new IllegalStateException("Simulated outbox failure");
        }).when(outboxEventRepository).saveAll(anyList());

        // Act & Assert
        assertThrows(IllegalStateException.class,
                () -> notificationService.createNotification(
                        client.getId(), "order-123", request));

        ArgumentCaptor<List<OutboxEvent>> captor = ArgumentCaptor.captor();

        verify(outboxEventRepository).saveAll(captor.capture());

        UUID notificationId = captor.getValue().get(0)
                .getNotification().getId();

        assertFalse(notificationRepository.findById(notificationId).isPresent());

        assertEquals(0L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM notification_channels WHERE notification_id = ?",
                Long.class,
                notificationId
        ));

        assertEquals(0L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM outbox_events WHERE notification_id = ?",
                Long.class,
                notificationId
        ));
    }

    @Test
    void shouldPreventDuplicateNotificationsDuringConcurrentRequests()
            throws Exception {

        // Arrange
        Client client = clientRepository.saveAndFlush(
                Client.builder()
                        .name("Test client " + UUID.randomUUID())
                        .status(ClientStatus.ACTIVE)
                        .build()
        );

        String idempotencyKey = "order-123";

        CreateNotificationRequestDto request =
                new CreateNotificationRequestDto(
                        "Order confirmed",
                        "Your order is ready",
                        List.of(new NotificationChannelRequestDto(
                                ChannelType.EMAIL,
                                "customer@example.com"))
                );

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);

        try {

            Callable<CreateNotificationResponseDto> task = () -> {

                barrier.await(5, TimeUnit.SECONDS);

                return notificationService.createNotification(
                        client.getId(), idempotencyKey, request);
            };

            // Act
            Future<CreateNotificationResponseDto> future1 =
                    executor.submit(task);

            Future<CreateNotificationResponseDto> future2 =
                    executor.submit(task);

            CreateNotificationResponseDto response1 =
                    future1.get(15, TimeUnit.SECONDS);

            CreateNotificationResponseDto response2 =
                    future2.get(15, TimeUnit.SECONDS);

            // Assert
            assertEquals(
                    response1.getNotificationId(),
                    response2.getNotificationId()
            );

            Long notificationCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM notifications WHERE client_id = ? AND idempotency_key = ?",
                    Long.class,
                    client.getId(),
                    idempotencyKey
            );

            assertEquals(1L, notificationCount);

            UUID notificationId = response1.getNotificationId();

            assertEquals(1L, jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM notification_channels WHERE notification_id = ?",
                    Long.class,
                    notificationId
            ));

            assertEquals(1L, jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM outbox_events WHERE notification_id = ?",
                    Long.class,
                    notificationId
            ));

        } finally {
            executor.shutdownNow();
        }
    }
}