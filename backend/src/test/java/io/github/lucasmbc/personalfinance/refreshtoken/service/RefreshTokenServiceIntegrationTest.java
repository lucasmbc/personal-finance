package io.github.lucasmbc.personalfinance.refreshtoken.service;

import io.github.lucasmbc.personalfinance.common.exception.BusinessException;
import io.github.lucasmbc.personalfinance.config.AbstractIntegrationTest;
import io.github.lucasmbc.personalfinance.refreshtoken.entity.RefreshToken;
import io.github.lucasmbc.personalfinance.refreshtoken.repository.RefreshTokenRepository;
import io.github.lucasmbc.personalfinance.refreshtoken.result.RefreshTokenRotation;
import io.github.lucasmbc.personalfinance.user.entity.User;
import io.github.lucasmbc.personalfinance.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = {
        "security.jwt.refresh-token-expiration-ms=604800000"
})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Testcontainers
@Import(RefreshTokenService.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class RefreshTokenServiceIntegrationTest extends AbstractIntegrationTest {

    private static final long TIMEOUT_SECONDS = 10;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private User user;

    @BeforeEach
    void setUp() {
        user = userRepository.saveAndFlush(
                new User(
                        "Integration Test",
                        "integration-" + UUID.randomUUID() + "@example.com",
                        "encoded-password"
                )
        );
    }

    // --------------------------------------------------
    // Successful rotation
    // --------------------------------------------------

    @Test
    void rotate_ShouldPersistNewTokenAndRevokeOldToken_WhenTokenIsValid() {
        // Arrange
        String oldRawToken = refreshTokenService.create(user);
        String oldHash = hashToken(oldRawToken);

        // Act
        RefreshTokenRotation result =
                refreshTokenService.rotate(oldRawToken);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.user().getId()).isEqualTo(user.getId());
        assertThat(result.refreshToken()).isNotBlank();
        assertThat(result.refreshToken()).isNotEqualTo(oldRawToken);

        RefreshToken oldToken = refreshTokenRepository
                .findByTokenHash(oldHash)
                .orElseThrow();

        RefreshToken newToken = refreshTokenRepository
                .findByTokenHash(hashToken(result.refreshToken()))
                .orElseThrow();

        assertThat(oldToken.isRevoked()).isTrue();

        assertThat(newToken.isRevoked()).isFalse();
        assertThat(newToken.getUser().getId()).isEqualTo(user.getId());

        assertThat(newToken.getTokenHash())
                .isNotEqualTo(result.refreshToken());
    }

    // --------------------------------------------------
    // Concurrent rotation
    // --------------------------------------------------

    @Test
    void rotate_ShouldAllowOnlyOneRequest_WhenSameTokenIsUsedConcurrently()
            throws Exception {

        // Arrange
        String oldRawToken = refreshTokenService.create(user);
        String oldHash = hashToken(oldRawToken);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Callable<RefreshTokenRotation> rotationTask = () -> {
            ready.countDown();

            if (!start.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException(
                        "Concurrent test start timed out."
                );
            }

            try {
                return refreshTokenService.rotate(oldRawToken);
            } catch (BusinessException exception) {
                return null;
            }
        };

        try {
            Future<RefreshTokenRotation> firstRequest =
                    executor.submit(rotationTask);

            Future<RefreshTokenRotation> secondRequest =
                    executor.submit(rotationTask);

            assertThat(ready.await(
                    TIMEOUT_SECONDS,
                    TimeUnit.SECONDS
            )).isTrue();

            // Libera as duas requisições simultaneamente.
            start.countDown();

            RefreshTokenRotation firstResult =
                    firstRequest.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);

            RefreshTokenRotation secondResult =
                    secondRequest.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);

            // Assert
            List<RefreshTokenRotation> successfulResults =
                    Stream.of(firstResult, secondResult)
                            .filter(Objects::nonNull)
                            .toList();

            assertThat(successfulResults).hasSize(1);

            RefreshToken oldToken = refreshTokenRepository
                    .findByTokenHash(oldHash)
                    .orElseThrow();

            assertThat(oldToken.isRevoked()).isTrue();

            List<RefreshToken> activeTokens =
                    refreshTokenRepository
                            .findAllByUser_IdAndRevokedAtIsNull(user.getId());

            assertThat(activeTokens).hasSize(1);

            assertThat(activeTokens.getFirst().getTokenHash())
                    .isEqualTo(
                            hashToken(successfulResults.getFirst().refreshToken())
                    );

        } finally {
            start.countDown();
            executor.shutdownNow();

            assertThat(executor.awaitTermination(
                    TIMEOUT_SECONDS,
                    TimeUnit.SECONDS
            )).isTrue();
        }
    }

    // --------------------------------------------------
    // Transaction rollback
    // --------------------------------------------------

    @Test
    void rotate_ShouldRollbackRevocation_WhenCreatingNewTokenFails() {
        // Arrange
        String oldRawToken = refreshTokenService.create(user);
        String oldHash = hashToken(oldRawToken);

        createFailingInsertTrigger();

        try {
            // Act & Assert
            assertThatThrownBy(
                    () -> refreshTokenService.rotate(oldRawToken)
            ).isInstanceOf(RuntimeException.class);

        } finally {
            dropFailingInsertTrigger();
        }

        // Verifica o estado persistido após o rollback.
        RefreshToken oldToken = refreshTokenRepository
                .findByTokenHash(oldHash)
                .orElseThrow();

        assertThat(oldToken.isRevoked()).isFalse();

        List<RefreshToken> activeTokens =
                refreshTokenRepository
                        .findAllByUser_IdAndRevokedAtIsNull(user.getId());

        assertThat(activeTokens).hasSize(1);
        assertThat(activeTokens.getFirst().getTokenHash())
                .isEqualTo(oldHash);
    }

    // --------------------------------------------------
    // PostgreSQL trigger helpers
    // --------------------------------------------------

    private void createFailingInsertTrigger() {
        jdbcTemplate.execute("""
                CREATE OR REPLACE FUNCTION fail_refresh_token_insert()
                RETURNS TRIGGER AS $$
                BEGIN
                    RAISE EXCEPTION 'Forced refresh token insert failure';
                END;
                $$ LANGUAGE plpgsql
                """);

        jdbcTemplate.execute("""
                CREATE TRIGGER trg_fail_refresh_token_insert
                BEFORE INSERT ON refresh_tokens
                FOR EACH ROW
                EXECUTE FUNCTION fail_refresh_token_insert()
                """);
    }

    private void dropFailingInsertTrigger() {
        jdbcTemplate.execute("""
                DROP TRIGGER IF EXISTS trg_fail_refresh_token_insert
                ON refresh_tokens
                """);

        jdbcTemplate.execute("""
                DROP FUNCTION IF EXISTS fail_refresh_token_insert()
                """);
    }

    // --------------------------------------------------
    // Helpers
    // --------------------------------------------------

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
