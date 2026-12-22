package io.github.lucasmbc.personalfinance.security.jwt;

import io.github.lucasmbc.personalfinance.user.entity.User;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    private static final String ISSUER = "personal-finance-api";

    private static final long EXPIRATION_MS = 900_000L;

    private static final String SECRET = Base64.getEncoder()
            .encodeToString(new byte[32]);

    private static final String INVALID_SECRET = Base64.getEncoder()
            .encodeToString(new byte[]{
                    1, 2, 3, 4, 5, 6, 7, 8,
                    9, 10, 11, 12, 13, 14, 15, 16,
                    17, 18, 19, 20, 21, 22, 23, 24,
                    25, 26, 27, 28, 29, 30, 31, 32
            });

    private JwtService jwtService;

    @Mock
    private User user;

    private UUID userId;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(
                SECRET,
                ISSUER,
                EXPIRATION_MS
        );

        userId = UUID.randomUUID();
    }

    // --------------------------------------------------
    // generateAccessToken
    // --------------------------------------------------

    @Test
    void generateAccessToken_ShouldReturnValidToken_WhenUserIsActive() {
        // Arrange
        given(user.getId()).willReturn(userId);
        given(user.isActive()).willReturn(true);

        // Act
        String token = jwtService.generateAccessToken(user);

        // Assert
        assertThat(token).isNotBlank();
        assertThat(jwtService.validateToken(token)).isTrue();
        assertThat(jwtService.getUserId(token)).isEqualTo(userId);
    }

    @Test
    void generateAccessToken_ShouldThrowException_WhenUserIsNull() {
        // Act & Assert
        assertThatThrownBy(() -> jwtService.generateAccessToken(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(
                        "An active user is required to generate an access token."
                );
    }

    @Test
    void generateAccessToken_ShouldThrowException_WhenUserIsInactive() {
        // Arrange
        given(user.isActive()).willReturn(false);

        // Act & Assert
        assertThatThrownBy(() -> jwtService.generateAccessToken(user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(
                        "An active user is required to generate an access token."
                );
    }

    // --------------------------------------------------
    // validateToken
    // --------------------------------------------------

    @Test
    void validateToken_ShouldReturnTrue_WhenTokenIsValid() {
        // Arrange
        given(user.getId()).willReturn(userId);
        given(user.isActive()).willReturn(true);

        String token = jwtService.generateAccessToken(user);

        // Act
        boolean result = jwtService.validateToken(token);

        // Assert
        assertThat(result).isTrue();
    }

    @Test
    void validateToken_ShouldReturnFalse_WhenTokenIsExpired() {
        // Arrange
        String token = generateExpiredToken();

        // Act
        boolean result = jwtService.validateToken(token);

        // Assert
        assertThat(result).isFalse();
    }

    @Test
    void validateToken_ShouldReturnFalse_WhenSignatureIsInvalid() {
        // Arrange
        String token = generateTokenWithDifferentSecret();

        // Act
        boolean result = jwtService.validateToken(token);

        // Assert
        assertThat(result).isFalse();
    }

    @Test
    void validateToken_ShouldReturnFalse_WhenIssuerIsDifferent() {
        // Arrange
        String token = generateTokenWithDifferentIssuer();

        // Act
        boolean result = jwtService.validateToken(token);

        // Assert
        assertThat(result).isFalse();
    }

    @Test
    void validateToken_ShouldReturnFalse_WhenTokenIsNull() {
        // Act
        boolean result = jwtService.validateToken(null);

        // Assert
        assertThat(result).isFalse();
    }

    @Test
    void validateToken_ShouldReturnFalse_WhenTokenIsBlank() {
        // Act
        boolean result = jwtService.validateToken(" ");

        // Assert
        assertThat(result).isFalse();
    }

    @Test
    void validateToken_ShouldReturnFalse_WhenTokenIsMalformed() {
        // Act
        boolean result = jwtService.validateToken("invalid.jwt.token");

        // Assert
        assertThat(result).isFalse();
    }

    // --------------------------------------------------
    // getUserId
    // --------------------------------------------------

    @Test
    void getUserId_ShouldReturnUserId_WhenTokenIsValid() {
        // Arrange
        given(user.getId()).willReturn(userId);
        given(user.isActive()).willReturn(true);

        String token = jwtService.generateAccessToken(user);

        // Act
        UUID result = jwtService.getUserId(token);

        // Assert
        assertThat(result).isEqualTo(userId);
    }

    @Test
    void getUserId_ShouldThrowException_WhenTokenIsExpired() {
        // Arrange
        String token = generateExpiredToken();

        // Act & Assert
        assertThatThrownBy(() -> jwtService.getUserId(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    // --------------------------------------------------
    // getExpirationDate
    // --------------------------------------------------

    @Test
    void getExpirationDate_ShouldReturnExpirationDate_WhenTokenIsValid() {
        // Arrange
        given(user.getId()).willReturn(userId);
        given(user.isActive()).willReturn(true);

        String token = jwtService.generateAccessToken(user);

        // Act
        Instant expiration = jwtService.getExpirationDate(token);

        // Assert
        assertThat(expiration)
                .isAfter(Instant.now())
                .isBefore(Instant.now().plusMillis(EXPIRATION_MS + 1000));
    }

    @Test
    void getExpirationDate_ShouldThrowException_WhenTokenIsExpired() {
        // Arrange
        String token = generateExpiredToken();

        // Act & Assert
        assertThatThrownBy(() -> jwtService.getExpirationDate(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    // --------------------------------------------------
    // Configuration
    // --------------------------------------------------

    @Test
    void constructor_ShouldThrowException_WhenExpirationIsZero() {
        // Act & Assert
        assertThatThrownBy(() -> new JwtService(
                SECRET,
                ISSUER,
                0
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("JWT expiration must be greater than zero.");
    }

    @Test
    void constructor_ShouldThrowException_WhenExpirationIsNegative() {
        // Act & Assert
        assertThatThrownBy(() -> new JwtService(
                SECRET,
                ISSUER,
                -1000
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("JWT expiration must be greater than zero.");
    }

    // --------------------------------------------------
    // Helpers
    // --------------------------------------------------

    private String generateExpiredToken() {
        Instant now = Instant.now();

        return Jwts.builder()
                .subject(userId.toString())
                .issuer(ISSUER)
                .issuedAt(Date.from(now.minusSeconds(120)))
                .expiration(Date.from(now.minusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(
                        Base64.getDecoder().decode(SECRET)
                ))
                .compact();
    }

    private String generateTokenWithDifferentSecret() {
        Instant now = Instant.now();

        return Jwts.builder()
                .subject(userId.toString())
                .issuer(ISSUER)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(600)))
                .signWith(Keys.hmacShaKeyFor(
                        Base64.getDecoder().decode(INVALID_SECRET)
                ))
                .compact();
    }

    private String generateTokenWithDifferentIssuer() {
        Instant now = Instant.now();

        return Jwts.builder()
                .subject(userId.toString())
                .issuer("another-application")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(600)))
                .signWith(Keys.hmacShaKeyFor(
                        Base64.getDecoder().decode(SECRET)
                ))
                .compact();
    }
}