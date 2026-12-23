package com.app.api_coffee.repository;

import com.app.api_coffee.model.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);
    boolean existsByUserIdAndCreatedAtAfter(Long userID, LocalDateTime time);
    void deleteByUserId(Long userId);
}
