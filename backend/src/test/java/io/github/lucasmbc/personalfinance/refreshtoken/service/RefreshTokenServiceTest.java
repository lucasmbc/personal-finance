package io.github.lucasmbc.personalfinance.refreshtoken.service;

import io.github.lucasmbc.personalfinance.common.exception.BusinessException;
import io.github.lucasmbc.personalfinance.common.exception.ResourceNotFoundException;
import io.github.lucasmbc.personalfinance.refreshtoken.entity.RefreshToken;
import io.github.lucasmbc.personalfinance.refreshtoken.repository.RefreshTokenRepository;
import io.github.lucasmbc.personalfinance.refreshtoken.result.RefreshTokenRotation;
import io.github.lucasmbc.personalfinance.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.*;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @InjectMocks
    private RefreshTokenService refreshTokenService;

    private User user;

    private final UUID userId = UUID.randomUUID();

    private static final String RAW_TOKEN =
            "valid-refresh-token-for-testing";

    private static final long REFRESH_TOKEN_EXPIRATION_MS = 604_800_000L;

    private static final String RAW_REFRESH_TOKEN = "old-refresh-token";

    private String tokenHash;

    private RefreshToken currentToken;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                refreshTokenService,
                "refreshTokenExpirationMs",
                REFRESH_TOKEN_EXPIRATION_MS
        );

        user = new User(
                "John Doe",
                "john@example.com",
                "hashed_password"
        );

        currentToken = new RefreshToken(
                user,
                hashToken(RAW_REFRESH_TOKEN),
                Instant.now().plusSeconds(3600)
        );

        tokenHash = hashToken(RAW_TOKEN);
    }

    // ==============================
    // CREATE
    // ==============================

    @Test
    @DisplayName("Should create refresh token for active user")
    void create_ShouldReturnRawTokenAndSaveHashedToken() {
        // Arrange
        ArgumentCaptor<RefreshToken> captor =
                ArgumentCaptor.forClass(RefreshToken.class);

        given(refreshTokenRepository.save(any(RefreshToken.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // Act
        String result = refreshTokenService.create(user);

        // Assert
        assertThat(result).isNotBlank();
        assertThat(result).isNotEqualTo(tokenHash);

        then(refreshTokenRepository).should()
                .save(captor.capture());

        RefreshToken savedToken = captor.getValue();

        assertThat(savedToken.getUser()).isEqualTo(user);
        assertThat(savedToken.getTokenHash())
                .isEqualTo(hashToken(result));
        assertThat(savedToken.getTokenHash())
                .isNotEqualTo(result);
        assertThat(savedToken.getExpiresAt())
                .isAfter(Instant.now());
    }

    @Test
    @DisplayName("Should generate different tokens for each creation")
    void create_ShouldGenerateUniqueTokens() {
        // Arrange
        given(refreshTokenRepository.save(any(RefreshToken.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // Act
        String firstToken = refreshTokenService.create(user);
        String secondToken = refreshTokenService.create(user);

        // Assert
        assertThat(firstToken).isNotEqualTo(secondToken);
    }

    @Test
    @DisplayName("Should throw when user is null")
    void create_ShouldThrowWhenUserIsNull() {
        // Act & Assert
        assertThatThrownBy(() -> refreshTokenService.create(null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("User is required.");

        then(refreshTokenRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when user is inactive")
    void create_ShouldThrowWhenUserIsInactive() {
        // Arrange
        user.deactivate();

        // Act & Assert
        assertThatThrownBy(() -> refreshTokenService.create(user))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Inactive users cannot create refresh tokens.");

        then(refreshTokenRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when expiration is invalid")
    void create_ShouldThrowWhenExpirationIsInvalid() {
        // Arrange
        ReflectionTestUtils.setField(
                refreshTokenService,
                "refreshTokenExpirationMs",
                0L
        );

        // Act & Assert
        assertThatThrownBy(() -> refreshTokenService.create(user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Refresh token expiration must be greater than zero.");

        then(refreshTokenRepository).shouldHaveNoInteractions();
    }

    // ==============================
    // VALIDATE
    // ==============================

    @Test
    @DisplayName("Should return refresh token when token is valid")
    void validate_ShouldReturnRefreshToken() {
        // Arrange
        RefreshToken refreshToken = createRefreshToken();

        given(refreshTokenRepository
                .findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
                        eq(tokenHash),
                        any(Instant.class)
                ))
                .willReturn(Optional.of(refreshToken));

        // Act
        RefreshToken result = refreshTokenService.validate(RAW_TOKEN);

        // Assert
        assertThat(result).isEqualTo(refreshToken);

        then(refreshTokenRepository).should()
                .findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
                        eq(tokenHash),
                        any(Instant.class)
                );
    }

    @Test
    @DisplayName("Should throw when refresh token does not exist")
    void validate_ShouldThrowWhenTokenDoesNotExist() {
        // Arrange
        given(refreshTokenRepository
                .findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
                        eq(tokenHash),
                        any(Instant.class)
                ))
                .willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> refreshTokenService.validate(RAW_TOKEN))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid or expired refresh token.");
    }

    @Test
    @DisplayName("Should throw when refresh token is expired")
    void validate_ShouldThrowWhenTokenIsExpired() {
        // Arrange
        given(refreshTokenRepository
                .findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
                        eq(tokenHash),
                        any(Instant.class)
                ))
                .willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> refreshTokenService.validate(RAW_TOKEN))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid or expired refresh token.");
    }

    @Test
    @DisplayName("Should throw when refresh token is revoked")
    void validate_ShouldThrowWhenTokenIsRevoked() {
        // Arrange
        given(refreshTokenRepository
                .findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
                        eq(tokenHash),
                        any(Instant.class)
                ))
                .willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> refreshTokenService.validate(RAW_TOKEN))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid or expired refresh token.");
    }

    @Test
    @DisplayName("Should throw when raw token is null")
    void validate_ShouldThrowWhenTokenIsNull() {
        // Act & Assert
        assertThatThrownBy(() -> refreshTokenService.validate(null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Refresh token is required.");

        then(refreshTokenRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when raw token is blank")
    void validate_ShouldThrowWhenTokenIsBlank() {
        // Act & Assert
        assertThatThrownBy(() -> refreshTokenService.validate(" "))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Refresh token is required.");

        then(refreshTokenRepository).shouldHaveNoInteractions();
    }

    // ==============================
    // REVOKE
    // ==============================

    @Test
    @DisplayName("Should revoke valid refresh token")
    void revoke_ShouldRevokeRefreshToken() {
        // Arrange
        RefreshToken refreshToken = createRefreshToken();

        given(refreshTokenRepository.findByTokenHash(tokenHash))
                .willReturn(Optional.of(refreshToken));

        given(refreshTokenRepository.save(refreshToken))
                .willReturn(refreshToken);

        // Act
        refreshTokenService.revoke(RAW_TOKEN);

        // Assert
        assertThat(refreshToken.isRevoked()).isTrue();
        assertThat(refreshToken.getRevokedAt()).isNotNull();

        then(refreshTokenRepository).should()
                .save(refreshToken);
    }

    @Test
    @DisplayName("Should throw when refresh token does not exist")
    void revoke_ShouldThrowWhenTokenDoesNotExist() {
        // Arrange
        given(refreshTokenRepository.findByTokenHash(tokenHash))
                .willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> refreshTokenService.revoke(RAW_TOKEN))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Refresh token not found.");

        then(refreshTokenRepository).should(never())
                .save(any(RefreshToken.class));
    }

    @Test
    @DisplayName("Should throw when refresh token is already revoked")
    void revoke_ShouldThrowWhenTokenIsAlreadyRevoked() {
        // Arrange
        RefreshToken refreshToken = createRefreshToken();
        refreshToken.revoke();

        given(refreshTokenRepository.findByTokenHash(tokenHash))
                .willReturn(Optional.of(refreshToken));

        // Act & Assert
        assertThatThrownBy(() -> refreshTokenService.revoke(RAW_TOKEN))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Refresh token has already been revoked.");

        then(refreshTokenRepository).should(never())
                .save(any(RefreshToken.class));
    }

    @Test
    @DisplayName("Should throw when refresh token is expired")
    void revoke_ShouldThrowWhenTokenIsExpired() {
        // Arrange
        RefreshToken refreshToken = createRefreshToken();

        ReflectionTestUtils.setField(
                refreshToken,
                "expiresAt",
                Instant.now().minusSeconds(60)
        );

        given(refreshTokenRepository.findByTokenHash(tokenHash))
                .willReturn(Optional.of(refreshToken));

        // Act & Assert
        assertThatThrownBy(() -> refreshTokenService.revoke(RAW_TOKEN))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Refresh token has expired.");

        then(refreshTokenRepository).should(never())
                .save(any(RefreshToken.class));
    }

    @Test
    @DisplayName("Should throw when raw token is null")
    void revoke_ShouldThrowWhenTokenIsNull() {
        // Act & Assert
        assertThatThrownBy(() -> refreshTokenService.revoke(null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Refresh token is required.");

        then(refreshTokenRepository).shouldHaveNoInteractions();
    }

    // ==============================
    // REVOKE ALL
    // ==============================

    @Test
    @DisplayName("Should revoke all refresh tokens for user")
    void revokeAllByUserId_ShouldRevokeAllTokens() {
        // Act
        refreshTokenService.revokeAllByUserId(userId);

        // Assert
        then(refreshTokenRepository).should()
                .revokeAllByUserId(eq(userId), any(Instant.class));
    }

    @Test
    @DisplayName("Should throw when user ID is null")
    void revokeAllByUserId_ShouldThrowWhenUserIdIsNull() {
        // Act & Assert
        assertThatThrownBy(() ->
                refreshTokenService.revokeAllByUserId(null)
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("User ID is required.");

        then(refreshTokenRepository).shouldHaveNoInteractions();
    }

    // ==============================
    // DELETE EXPIRED
    // ==============================

    @Test
    @DisplayName("Should delete expired refresh tokens")
    void deleteExpiredTokens_ShouldDeleteExpiredTokens() {
        // Arrange
        given(refreshTokenRepository.deleteExpiredTokens(any(Instant.class)))
                .willReturn(3);

        // Act
        int result = refreshTokenService.deleteExpiredTokens();

        // Assert
        assertThat(result).isEqualTo(3);

        then(refreshTokenRepository).should()
                .deleteExpiredTokens(any(Instant.class));
    }

    @Test
    @DisplayName("Should return zero when there are no expired tokens")
    void deleteExpiredTokens_ShouldReturnZeroWhenNoTokensExist() {
        // Arrange
        given(refreshTokenRepository.deleteExpiredTokens(any(Instant.class)))
                .willReturn(0);

        // Act
        int result = refreshTokenService.deleteExpiredTokens();

        // Assert
        assertThat(result).isZero();
    }

    // --------------------------------------------------
    // rotate
    // --------------------------------------------------

    @Test
    @DisplayName("Should revoke current token and create new token when token is valid")
    void rotate_ShouldRevokeCurrentTokenAndCreateNewToken_WhenTokenIsValid() {
        // Arrange
        given(refreshTokenRepository.findByTokenHashForUpdate(
                hashToken(RAW_REFRESH_TOKEN)
        )).willReturn(Optional.of(currentToken));

        given(refreshTokenRepository.save(any(RefreshToken.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // Act
        RefreshTokenRotation result =
                refreshTokenService.rotate(RAW_REFRESH_TOKEN);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.user()).isEqualTo(user);
        assertThat(result.refreshToken()).isNotBlank();
        assertThat(result.refreshToken()).isNotEqualTo(RAW_REFRESH_TOKEN);

        assertThat(currentToken.isRevoked()).isTrue();

        ArgumentCaptor<RefreshToken> captor =
                ArgumentCaptor.forClass(RefreshToken.class);

        then(refreshTokenRepository).should()
                .save(captor.capture());

        RefreshToken savedToken = captor.getValue();

        assertThat(savedToken.getUser()).isEqualTo(user);
        assertThat(savedToken.getTokenHash())
                .isEqualTo(hashToken(result.refreshToken()));

        assertThat(savedToken.getTokenHash())
                .isNotEqualTo(result.refreshToken());

        assertThat(savedToken.isRevoked()).isFalse();

        then(refreshTokenRepository).should()
                .findByTokenHashForUpdate(
                        hashToken(RAW_REFRESH_TOKEN)
                );
    }

    @Test
    @DisplayName("Should throw exception when token is null")
    void rotate_ShouldThrowException_WhenTokenIsNull() {
        // Act & Assert
        assertThatThrownBy(() -> refreshTokenService.rotate(null))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    @DisplayName("Should throw exception when token is blank")
    void rotate_ShouldThrowException_WhenTokenIsBlank() {
        // Act & Assert
        assertThatThrownBy(() -> refreshTokenService.rotate(" "))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    @DisplayName("Should throw exception when token does not exist")
    void rotate_ShouldThrowException_WhenTokenDoesNotExist() {
        // Arrange
        given(refreshTokenRepository.findByTokenHashForUpdate(
                hashToken(RAW_REFRESH_TOKEN)
        )).willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(
                () -> refreshTokenService.rotate(RAW_REFRESH_TOKEN)
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid or expired refresh token.");

        then(refreshTokenRepository).should(never())
                .save(any(RefreshToken.class));
    }

    @Test
    @DisplayName("Should throw exception when token is expired")
    void rotate_ShouldThrowException_WhenTokenIsExpired() {
        // Arrange
        RefreshToken expiredToken = new RefreshToken(
                user,
                hashToken(RAW_REFRESH_TOKEN),
                Instant.now().minusSeconds(60)
        );

        given(refreshTokenRepository.findByTokenHashForUpdate(
                hashToken(RAW_REFRESH_TOKEN)
        )).willReturn(Optional.of(expiredToken));

        // Act & Assert
        assertThatThrownBy(
                () -> refreshTokenService.rotate(RAW_REFRESH_TOKEN)
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid or expired refresh token.");

        then(refreshTokenRepository).should(never())
                .save(any(RefreshToken.class));
    }

    @Test
    @DisplayName("Should throw exception when token is already revoked")
    void rotate_ShouldThrowException_WhenTokenIsAlreadyRevoked() {
        // Arrange
        currentToken.revoke();

        given(refreshTokenRepository.findByTokenHashForUpdate(
                hashToken(RAW_REFRESH_TOKEN)
        )).willReturn(Optional.of(currentToken));

        // Act & Assert
        assertThatThrownBy(
                () -> refreshTokenService.rotate(RAW_REFRESH_TOKEN)
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid or expired refresh token.");

        then(refreshTokenRepository).should(never())
                .save(any(RefreshToken.class));
    }

    @Test
    @DisplayName("Should throw exception when user is inactive")
    void rotate_ShouldThrowException_WhenUserIsInactive() {
        // Arrange
        user.deactivate();

        given(refreshTokenRepository.findByTokenHashForUpdate(
                hashToken(RAW_REFRESH_TOKEN)
        )).willReturn(Optional.of(currentToken));

        // Act & Assert
        assertThatThrownBy(
                () -> refreshTokenService.rotate(RAW_REFRESH_TOKEN)
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid or expired refresh token.");

        then(refreshTokenRepository).should(never())
                .save(any(RefreshToken.class));
    }

    @Test
    @DisplayName("Should propagate exception when saving new token fails")
    void rotate_ShouldPropagateException_WhenSavingNewTokenFails() {
        // Arrange
        given(refreshTokenRepository.findByTokenHashForUpdate(
                hashToken(RAW_REFRESH_TOKEN)
        )).willReturn(Optional.of(currentToken));

        willThrow(new RuntimeException("Database error"))
                .given(refreshTokenRepository)
                .save(any(RefreshToken.class));

        // Act & Assert
        assertThatThrownBy(
                () -> refreshTokenService.rotate(RAW_REFRESH_TOKEN)
        )
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Database error");

        then(refreshTokenRepository).should()
                .save(any(RefreshToken.class));
    }

    // ==============================
    // HELPERS
    // ==============================

    private RefreshToken createRefreshToken() {
        return new RefreshToken(
                user,
                tokenHash,
                Instant.now().plusSeconds(3600)
        );
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawToken.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}