package io.github.lucasmbc.personalfinance.refreshtoken.repository;

import io.github.lucasmbc.personalfinance.config.AbstractIntegrationTest;
import io.github.lucasmbc.personalfinance.refreshtoken.entity.RefreshToken;
import io.github.lucasmbc.personalfinance.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class RefreshTokenRepositoryTest extends AbstractIntegrationTest {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldFindValidTokenByHash() {
        // Arrange
        User user = new User(
                "Lucas",
                "lucas@example.com",
                "hashed_password"
        );

        entityManager.persist(user);

        RefreshToken token = new RefreshToken(
                user,
                "token_hash_123",
                Instant.now().plusSeconds(3600)
        );

        entityManager.persist(token);
        entityManager.flush();

        // Act
        var result =
                refreshTokenRepository
                        .findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
                                "token_hash_123",
                                Instant.now()
                        );

        // Assert
        assertThat(result).isPresent();
        assertThat(result.get().getTokenHash())
                .isEqualTo("token_hash_123");
    }

    @Test
    void shouldNotFindRevokedTokenAsValid() {
        // Arrange
        User user = new User(
                "Lucas",
                "lucas@example.com",
                "hashed_password"
        );

        entityManager.persist(user);

        RefreshToken token = new RefreshToken(
                user,
                "revoked_hash",
                Instant.now().plusSeconds(3600)
        );

        entityManager.persist(token);
        token.revoke();
        entityManager.flush();

        // Act
        var result =
                refreshTokenRepository
                        .findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
                                "revoked_hash",
                                Instant.now()
                        );

        // Assert
        assertThat(result).isEmpty();
    }

    @Test
    void shouldRevokeAllActiveTokensByUserId() {
        // Arrange
        User user = new User(
                "Lucas",
                "lucas@example.com",
                "hashed_password"
        );

        entityManager.persist(user);

        RefreshToken token1 = new RefreshToken(
                user,
                "hash_1",
                Instant.now().plusSeconds(3600)
        );

        RefreshToken token2 = new RefreshToken(
                user,
                "hash_2",
                Instant.now().plusSeconds(7200)
        );

        entityManager.persist(token1);
        entityManager.persist(token2);
        entityManager.flush();

        // Act
        int updated = refreshTokenRepository.revokeAllByUserId(
                user.getId(),
                Instant.now()
        );

        entityManager.clear();

        // Assert
        assertThat(updated).isEqualTo(2);

        var activeTokens =
                refreshTokenRepository.findAllByUser_IdAndRevokedAtIsNull(
                        user.getId()
                );

        assertThat(activeTokens).isEmpty();
    }
}