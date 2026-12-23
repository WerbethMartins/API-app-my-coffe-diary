package com.app.api_coffee.service;

import com.app.api_coffee.exception.BusinessException;
import com.app.api_coffee.model.PasswordResetToken;
import com.app.api_coffee.model.User;
import com.app.api_coffee.repository.PasswordResetTokenRepository;
import com.app.api_coffee.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

import static java.util.Objects.hash;

@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Value("${app.password-reset.expiration-minutes:30}")
    private long expirationMinutes;

    @Transactional
    public void requestReset(String rawEmail) {
        String email = rawEmail.trim().toLowerCase();

        userRepository.findByEmail(email).ifPresent(user -> {
            // No máximo um pedido por minuto por usuário
            if(tokenRepository.existsByUserIdAndCreatedAtAfter(
                    user.getId(), LocalDateTime.now().minusMinutes(1))) {
                return;
            }

            tokenRepository.deleteByUserId(user.getId()); // Invalida links anteriores

            String rawToken = generateToken();
            PasswordResetToken token = new PasswordResetToken();
            token.setUser(user);
            token.setTokenHash(String.valueOf(hash(rawToken)));
            token.setExpiresAt(LocalDateTime.now().plusMinutes(expirationMinutes));
            tokenRepository.save(token);

            mailService.sendPasswordReset(
                    user.getEmail(), frontendUrl + "/reset-password?token=" + rawToken
            );
        });
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        PasswordResetToken token = tokenRepository.findByTokenHash(String.valueOf(hash(rawToken)))
                .filter(t -> t.getExpiresAt().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new BusinessException("Link inválido ou expirado"));

        User user = token.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        tokenRepository.deleteByUserId(user.getId()); // Uso único
    }

    private String generateToken() {
        byte[] bytes = new byte[32]; // 256 bits
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e){
            throw new IllegalStateException(e);
        }

    }

}
