package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.entity.NotificationState;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NotificationStateRepository extends JpaRepository<NotificationState, Long> {
    Optional<NotificationState> findByUsername(String username);
}
