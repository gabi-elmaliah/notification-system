package com.gabby.notification_system.repository;

import com.gabby.notification_system.entity.ApiKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ApiKeyRepository extends JpaRepository<ApiKey, UUID> {
        Optional<ApiKey> findByKeyHash(String keyHash);

}
