package io.github.lucasmbc.personalfinance.accountbalance.entity;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import io.github.lucasmbc.personalfinance.account.entity.AccountType;
import io.github.lucasmbc.personalfinance.category.entity.Category;
import io.github.lucasmbc.personalfinance.category.entity.CategoryType;
import io.github.lucasmbc.personalfinance.config.AbstractIntegrationTest;
import io.github.lucasmbc.personalfinance.transaction.entity.Transaction;
import io.github.lucasmbc.personalfinance.transfer.entity.Transfer;
import io.github.lucasmbc.personalfinance.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AccountBalanceViewTest extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldCalculateAccountBalanceConsideringCompletedMovements() {
        // Arrange
        User user = new User(
                "Lucas",
                "lucas@example.com",
                "hashed_password"
        );

        entityManager.persist(user);

        Account checking = new Account(
                user,
                "Conta Corrente",
                AccountType.CHECKING,
                new BigDecimal("1000.00"),
                null
        );

        Account savings = new Account(
                user,
                "Poupança",
                AccountType.SAVINGS,
                new BigDecimal("500.00"),
                null
        );

        Category expenseCategory = new Category(
                user,
                "Alimentação",
                CategoryType.EXPENSE,
                null,
                null,
                null
        );

        entityManager.persist(checking);
        entityManager.persist(savings);
        entityManager.persist(expenseCategory);

        Transaction expense = new Transaction(
                user,
                checking,
                expenseCategory,
                "Supermercado",
                new BigDecimal("100.00"),
                CategoryType.EXPENSE,
                LocalDate.now(),
                null,
                null
        );

        expense.complete(LocalDate.now());

        Transfer transfer = new Transfer(
                user,
                checking,
                savings,
                new BigDecimal("200.00"),
                LocalDate.now(),
                "Transferência para poupança"
        );

        entityManager.persist(expense);
        entityManager.persist(transfer);

        // Garante que os INSERTs sejam executados antes da consulta SQL.
        entityManager.flush();

        // Act
        BigDecimal checkingBalance = jdbcTemplate.queryForObject(
                """
                SELECT current_balance
                FROM account_balances
                WHERE account_id = ?
                """,
                BigDecimal.class,
                checking.getId()
        );

        BigDecimal savingsBalance = jdbcTemplate.queryForObject(
                """
                SELECT current_balance
                FROM account_balances
                WHERE account_id = ?
                """,
                BigDecimal.class,
                savings.getId()
        );

        // Assert
        assertThat(checkingBalance).isEqualByComparingTo("700.00");
        assertThat(savingsBalance).isEqualByComparingTo("700.00");
    }
}
