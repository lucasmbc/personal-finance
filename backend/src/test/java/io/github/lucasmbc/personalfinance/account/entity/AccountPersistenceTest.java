package io.github.lucasmbc.personalfinance.account.entity;

import io.github.lucasmbc.personalfinance.config.AbstractIntegrationTest;
import io.github.lucasmbc.personalfinance.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.math.BigDecimal;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AccountPersistenceTest extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistAccountAssociatedWithUser() {
        // Arrange
        User user = new User(
                "Lucas",
                "lucas@example.com",
                "hashed_password"
        );

        entityManager.persist(user);

        Account account = new Account(
                user,
                "Conta Nubank",
                AccountType.CHECKING,
                new BigDecimal("1500.00"),
                "Conta principal"
        );

        // Act
        entityManager.persist(account);
        entityManager.flush();
        entityManager.clear();

        Account savedAccount =
                entityManager.find(Account.class, account.getId());

        // Assert
        assertThat(savedAccount).isNotNull();
        assertThat(savedAccount.getUser().getId()).isEqualTo(user.getId());
        assertThat(savedAccount.getName()).isEqualTo("Conta Nubank");
        assertThat(savedAccount.getType()).isEqualTo(AccountType.CHECKING);
        assertThat(savedAccount.getInitialBalance())
                .isEqualByComparingTo("1500.00");
        assertThat(savedAccount.getCurrency()).isEqualTo("BRL");
        assertThat(savedAccount.isActive()).isTrue();
    }
}