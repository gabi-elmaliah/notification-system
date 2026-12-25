package com.gabby.notification_system.sequurity;

import com.gabby.notification_system.entity.ApiKey;
import com.gabby.notification_system.entity.Client;
import com.gabby.notification_system.enums.ApiKeyStatus;
import com.gabby.notification_system.enums.ClientStatus;
import com.gabby.notification_system.repository.ApiKeyRepository;
import com.gabby.notification_system.security.ApiKeyAuthenticationService;
import com.gabby.notification_system.security.ApiKeyHasher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.BadCredentialsException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApiKeyAuthenticationServiceTest {

    @Mock
    private ApiKeyRepository apiKeyRepository;

    @Mock
    private ApiKeyHasher apiKeyHasher;

    @InjectMocks
    private ApiKeyAuthenticationService authenticationService;

    @Test
    void shouldAuthenticateValidApiKey() {

        // Arrange
        String rawApiKey = "test-api-key";
        String keyHash = "hashed-api-key";
        UUID clientId = UUID.randomUUID();

        Client client = mock(Client.class);
        ApiKey apiKey = mock(ApiKey.class);

        when(apiKeyHasher.hash(rawApiKey))
                .thenReturn(keyHash);

        when(apiKeyRepository.findByKeyHash(keyHash))
                .thenReturn(Optional.of(apiKey));

        when(apiKey.getStatus())
                .thenReturn(ApiKeyStatus.ACTIVE);

        when(apiKey.getExpiresAt())
                .thenReturn(Instant.now().plusSeconds(3600));

        when(apiKey.getClient()).thenReturn(client);

        when(client.getStatus()).thenReturn(ClientStatus.ACTIVE);

        when(client.getId()).thenReturn(clientId);

        // Act
        UUID result = authenticationService.authenticate(rawApiKey);

        // Assert
        assertEquals(clientId, result);
    }

    @Test
    void shouldRejectInvalidApiKey() {

        // Arrange
        String rawApiKey = "invalid-api-key";
        String keyHash = "hashed-invalid-key";

        when(apiKeyHasher.hash(rawApiKey))
                .thenReturn(keyHash);

        when(apiKeyRepository.findByKeyHash(keyHash))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(BadCredentialsException.class,
                () -> authenticationService.authenticate(rawApiKey));
    }

    @Test
    void shouldRejectNullApiKey() {

        assertThrows(BadCredentialsException.class,
                () -> authenticationService.authenticate(null));
    }

    @Test
    void shouldRejectBlankApiKey() {

        assertThrows(BadCredentialsException.class,
                () -> authenticationService.authenticate("   "));
    }

    @Test
    void shouldRejectExpiredApiKey() {

        // Arrange
        String rawApiKey = "test-api-key";
        String keyHash = "hashed-api-key";

        ApiKey apiKey = mock(ApiKey.class);

        when(apiKeyHasher.hash(rawApiKey))
                .thenReturn(keyHash);

        when(apiKeyRepository.findByKeyHash(keyHash))
                .thenReturn(Optional.of(apiKey));

        when(apiKey.getStatus())
                .thenReturn(ApiKeyStatus.ACTIVE);

        when(apiKey.getExpiresAt())
                .thenReturn(Instant.now().minusSeconds(3600));

        // Act & Assert
        assertThrows(CredentialsExpiredException.class,
                () -> authenticationService.authenticate(rawApiKey));
    }

    @Test
    void shouldRejectRevokedApiKey() {

        // Arrange
        String rawApiKey = "test-api-key";
        String keyHash = "hashed-api-key";

        ApiKey apiKey = mock(ApiKey.class);

        when(apiKeyHasher.hash(rawApiKey))
                .thenReturn(keyHash);

        when(apiKeyRepository.findByKeyHash(keyHash))
                .thenReturn(Optional.of(apiKey));

        when(apiKey.getStatus())
                .thenReturn(ApiKeyStatus.REVOKED);

        // Act & Assert
        assertThrows(BadCredentialsException.class,
                () -> authenticationService.authenticate(rawApiKey));
    }

    @Test
    void shouldRejectInactiveClient() {

        // Arrange
        String rawApiKey = "test-api-key";
        String keyHash = "hashed-api-key";

        ApiKey apiKey = mock(ApiKey.class);
        Client client = mock(Client.class);

        when(apiKeyHasher.hash(rawApiKey))
                .thenReturn(keyHash);

        when(apiKeyRepository.findByKeyHash(keyHash))
                .thenReturn(Optional.of(apiKey));

        when(apiKey.getStatus())
                .thenReturn(ApiKeyStatus.ACTIVE);

        when(apiKey.getExpiresAt())
                .thenReturn(Instant.now().plusSeconds(3600));

        when(apiKey.getClient())
                .thenReturn(client);

        when(client.getStatus())
                .thenReturn(ClientStatus.INACTIVE);

        // Act & Assert
        assertThrows(DisabledException.class,
                () -> authenticationService.authenticate(rawApiKey));
    }

}