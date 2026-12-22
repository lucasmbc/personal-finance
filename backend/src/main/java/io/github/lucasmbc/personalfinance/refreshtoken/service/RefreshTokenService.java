package io.github.lucasmbc.personalfinance.refreshtoken.service;

import io.github.lucasmbc.personalfinance.common.exception.BusinessException;
import io.github.lucasmbc.personalfinance.common.exception.ResourceNotFoundException;
import io.github.lucasmbc.personalfinance.refreshtoken.result.RefreshTokenRotation;
import io.github.lucasmbc.personalfinance.refreshtoken.entity.RefreshToken;
import io.github.lucasmbc.personalfinance.refreshtoken.repository.RefreshTokenRepository;
import io.github.lucasmbc.personalfinance.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final int TOKEN_BYTES = 32;

    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${security.jwt.refresh-token-expiration-ms:604800000}")
    private long refreshTokenExpirationMs;

    @Transactional
    public String create(User user) {
        if (user == null) {
            throw new BusinessException("User is required.");
        }

        if (!user.isActive()) {
            throw new BusinessException("Inactive users cannot create refresh tokens.");
        }

        if (refreshTokenExpirationMs <= 0) {
            throw new IllegalStateException(
                    "Refresh token expiration must be greater than zero."
            );
        }

        String rawToken = generateToken();
        String tokenHash = hashToken(rawToken);

        Instant expiresAt = Instant.now()
                .plusMillis(refreshTokenExpirationMs);

        RefreshToken refreshToken = new RefreshToken(
                user,
                tokenHash,
                expiresAt
        );

        refreshTokenRepository.save(refreshToken);

        return rawToken;
    }

    @Transactional(readOnly = true)
    public RefreshToken validate(String rawToken) {
        validateRawToken(rawToken);

        String tokenHash = hashToken(rawToken);

        return refreshTokenRepository
                .findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
                        tokenHash,
                        Instant.now()
                )
                .orElseThrow(() ->
                        new BusinessException("Invalid or expired refresh token.")
                );
    }

    @Transactional
    public void revoke(String rawToken) {
        validateRawToken(rawToken);

        String tokenHash = hashToken(rawToken);

        RefreshToken refreshToken = refreshTokenRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Refresh token not found.")
                );

        if (refreshToken.isRevoked()) {
            throw new BusinessException("Refresh token has already been revoked.");
        }

        if (refreshToken.isExpired()) {
            throw new BusinessException("Refresh token has expired.");
        }

        refreshToken.revoke();

        refreshTokenRepository.save(refreshToken);
    }

    @Transactional
    public void revokeAllByUserId(UUID userId) {
        if (userId == null) {
            throw new BusinessException("User ID is required.");
        }

        refreshTokenRepository.revokeAllByUserId(
                userId,
                Instant.now()
        );
    }

    @Transactional
    public int deleteExpiredTokens() {
        return refreshTokenRepository.deleteExpiredTokens(
                Instant.now()
        );
    }

    @Transactional
    public RefreshTokenRotation rotate(String rawToken) {

        validateRawToken(rawToken);

        String tokenHash = hashToken(rawToken);

        RefreshToken currentToken = refreshTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new BusinessException(
                        "Invalid or expired refresh token."
                ));

        if (currentToken.isRevoked() || currentToken.isExpired()) {
            throw new BusinessException(
                    "Invalid or expired refresh token."
            );
        }

        User user = currentToken.getUser();

        if (user == null || !user.isActive()) {
            throw new BusinessException(
                    "Invalid or expired refresh token."
            );
        }

        // Invalida o token anterior.
        currentToken.revoke();

        // Cria e persiste um novo token.
        String newRefreshToken = create(user);

        return new RefreshTokenRotation(
                user,
                newRefreshToken
        );
    }

    private String generateToken() {
        byte[] randomBytes = new byte[TOKEN_BYTES];

        SECURE_RANDOM.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawToken.getBytes(java.nio.charset.StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is not available.",
                    exception
            );
        }
    }

    private void validateRawToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new BusinessException("Refresh token is required.");
        }
    }
}
