package io.github.lucasmbc.personalfinance.usersettings.repository;

import io.github.lucasmbc.personalfinance.config.AbstractIntegrationTest;
import io.github.lucasmbc.personalfinance.user.entity.User;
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
class UserSettingsRepositoryTest extends AbstractIntegrationTest {

    @Autowired
    private UserSettingsRepository userSettingsRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldFindSettingsByUserId() {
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

        entityManager.persist(user);
        entityManager.flush();

        // Act
        var result = userSettingsRepository.findById(user.getId());

        // Assert
        assertThat(result).isPresent();
        assertThat(result.get().getUserId()).isEqualTo(user.getId());
        assertThat(result.get().getTheme()).isEqualTo(Theme.DARK);
    }
}