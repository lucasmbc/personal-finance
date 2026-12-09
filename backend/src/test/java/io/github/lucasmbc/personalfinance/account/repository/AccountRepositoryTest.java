package io.github.lucasmbc.personalfinance.account.repository;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import io.github.lucasmbc.personalfinance.config.AbstractIntegrationTest;
import io.github.lucasmbc.personalfinance.support.TestDataFactory;
import io.github.lucasmbc.personalfinance.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AccountRepositoryTest extends AbstractIntegrationTest {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldFindAccountsByUserId() {
        // Arrange
        User user = TestDataFactory.createUser(
                entityManager,
                "lucas@example.com"
        );

        TestDataFactory.createAccount(
                entityManager,
                user,
                "Nubank",
                new BigDecimal("1000.00")
        );

        TestDataFactory.createAccount(
                entityManager,
                user,
                "Poupança",
                new BigDecimal("500.00")
        );

        entityManager.flush();

        // Act
        Page<Account> result = accountRepository.findAllByUser_Id(
                user.getId(),
                PageRequest.of(0, 10)
        );

        // Assert
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    @Test
    void shouldNotReturnAccountsFromAnotherUser() {
        // Arrange
        User user1 = TestDataFactory.createUser(
                entityManager,
                "user1@example.com"
        );

        User user2 = TestDataFactory.createUser(
                entityManager,
                "user2@example.com"
        );

        TestDataFactory.createAccount(
                entityManager,
                user1,
                "Conta 1",
                BigDecimal.ZERO
        );

        TestDataFactory.createAccount(
                entityManager,
                user2,
                "Conta 2",
                BigDecimal.ZERO
        );

        entityManager.flush();

        // Act
        Page<Account> result = accountRepository.findAllByUser_Id(
                user1.getId(),
                PageRequest.of(0, 10)
        );

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().getName())
                .isEqualTo("Conta 1");
    }

    @Test
    void shouldFindOnlyActiveAccounts() {
        // Arrange
        User user = TestDataFactory.createUser(
                entityManager,
                "lucas@example.com"
        );

        Account activeAccount = TestDataFactory.createAccount(
                entityManager,
                user,
                "Conta ativa",
                BigDecimal.ZERO
        );

        Account inactiveAccount = TestDataFactory.createAccount(
                entityManager,
                user,
                "Conta inativa",
                BigDecimal.ZERO
        );

        inactiveAccount.deactivate();

        entityManager.flush();

        // Act
        Page<Account> result =
                accountRepository.findAllByUser_IdAndActiveTrue(
                        user.getId(),
                        PageRequest.of(0, 10)
                );

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().getId())
                .isEqualTo(activeAccount.getId());
    }
}