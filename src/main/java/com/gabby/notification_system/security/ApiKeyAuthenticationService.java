package com.gabby.notification_system.security;

import com.gabby.notification_system.entity.ApiKey;
import com.gabby.notification_system.enums.ApiKeyStatus;
import com.gabby.notification_system.enums.ClientStatus;
import com.gabby.notification_system.repository.ApiKeyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ApiKeyAuthenticationService {

    private final ApiKeyRepository apiKeyRepository;
    private final ApiKeyHasher apiKeyHasher;

    @Transactional(readOnly = true)
    public UUID authenticate(String rawApiKey) {

        if (rawApiKey == null || rawApiKey.isBlank()) {
            throw new BadCredentialsException("Missing API key");
        }

        String keyHash = apiKeyHasher.hash(rawApiKey);

        ApiKey apiKey = apiKeyRepository.findByKeyHash(keyHash)
                .orElseThrow(() ->
                        new BadCredentialsException("Invalid API key"));

        if (apiKey.getStatus() != ApiKeyStatus.ACTIVE) {
            throw new BadCredentialsException("Inactive API key");
        }

        if (apiKey.getExpiresAt() != null &&
                !apiKey.getExpiresAt().isAfter(Instant.now())) {
            throw new CredentialsExpiredException("Expired API key");
        }

        if (apiKey.getClient().getStatus() != ClientStatus.ACTIVE) {
            throw new DisabledException("Inactive client");
        }

        return apiKey.getClient().getId();
    }
}