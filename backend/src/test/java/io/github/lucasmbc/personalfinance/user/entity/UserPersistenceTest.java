package io.github.lucasmbc.personalfinance.user.entity;

import io.github.lucasmbc.personalfinance.config.AbstractIntegrationTest;
import io.github.lucasmbc.personalfinance.usersettings.entity.Theme;
import io.github.lucasmbc.personalfinance.usersettings.entity.UserSettings;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserPersistenceTest extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistUserSuccessfully() {
        // Arrange
        User user = new User(
                "Lucas",
                "lucas@example.com",
                "hashed_password"
        );

        // Act
        entityManager.persist(user);
        entityManager.flush();
        entityManager.clear();

        User savedUser = entityManager.find(User.class, user.getId());

        // Assert
        assertThat(savedUser).isNotNull();
        assertThat(savedUser.getId()).isNotNull();
        assertThat(savedUser.getName()).isEqualTo("Lucas");
        assertThat(savedUser.getEmail()).isEqualTo("lucas@example.com");
        assertThat(savedUser.isActive()).isTrue();
        assertThat(savedUser.getCreatedAt()).isNotNull();
        assertThat(savedUser.getUpdatedAt()).isNotNull();
    }

    @Test
    void shouldPersistUserWithSettings() {
        // Arrange
        User user = new User(
                "Lucas",
                "lucas@example.com",
                "hashed_password"
        );

        UserSettings settings = new UserSettings(
                "BRL",
                "pt-BR",
                Theme.DARK
        );

        user.setSettings(settings);

        // Act
        entityManager.persist(user);
        entityManager.flush();

        var userId = user.getId();

        entityManager.clear();

        User savedUser = entityManager.find(User.class, userId);
        UserSettings savedSettings =
                entityManager.find(UserSettings.class, userId);

        // Assert
        assertThat(savedUser).isNotNull();
        assertThat(savedSettings).isNotNull();

        assertThat(savedSettings.getUserId()).isEqualTo(userId);
        assertThat(savedSettings.getCurrency()).isEqualTo("BRL");
        assertThat(savedSettings.getLanguage()).isEqualTo("pt-BR");
        assertThat(savedSettings.getTheme()).isEqualTo(Theme.DARK);
    }
}