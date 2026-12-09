package io.github.lucasmbc.personalfinance.accountbalance.repository.query;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import io.github.lucasmbc.personalfinance.category.entity.Category;
import io.github.lucasmbc.personalfinance.category.entity.CategoryType;
import io.github.lucasmbc.personalfinance.config.AbstractIntegrationTest;
import io.github.lucasmbc.personalfinance.support.TestDataFactory;
import io.github.lucasmbc.personalfinance.transaction.entity.Transaction;
import io.github.lucasmbc.personalfinance.transfer.entity.Transfer;
import io.github.lucasmbc.personalfinance.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(AccountBalanceQueryRepository.class)
class AccountBalanceQueryRepositoryTest extends AbstractIntegrationTest {

    @Autowired
    private AccountBalanceQueryRepository accountBalanceQueryRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldCalculateBalancesForAllUserAccounts() {
        // Arrange
        User user = TestDataFactory.createUser(
                entityManager,
                "lucas@example.com"
        );

        Account checking = TestDataFactory.createAccount(
                entityManager,
                user,
                "Conta corrente",
                new BigDecimal("1000.00")
        );

        Account savings = TestDataFactory.createAccount(
                entityManager,
                user,
                "Poupança",
                new BigDecimal("500.00")
        );

        Category expenseCategory = TestDataFactory.createCategory(
                entityManager,
                user,
                "Alimentação",
                CategoryType.EXPENSE
        );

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
        entityManager.flush();

        // Act
        var balances =
                accountBalanceQueryRepository.findAllByUserId(user.getId());

        // Assert
        assertThat(balances).hasSize(2);

        var checkingBalance = balances.stream()
                .filter(balance -> balance.accountId().equals(checking.getId()))
                .findFirst()
                .orElseThrow();

        var savingsBalance = balances.stream()
                .filter(balance -> balance.accountId().equals(savings.getId()))
                .findFirst()
                .orElseThrow();

        assertThat(checkingBalance.currentBalance())
                .isEqualByComparingTo("700.00");

        assertThat(savingsBalance.currentBalance())
                .isEqualByComparingTo("700.00");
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
                "Conta usuário 1",
                new BigDecimal("1000.00")
        );

        TestDataFactory.createAccount(
                entityManager,
                user2,
                "Conta usuário 2",
                new BigDecimal("2000.00")
        );

        entityManager.flush();

        // Act
        var balances =
                accountBalanceQueryRepository.findAllByUserId(user1.getId());

        // Assert
        assertThat(balances).hasSize(1);
        assertThat(balances.getFirst().userId()).isEqualTo(user1.getId());
        assertThat(balances.getFirst().currentBalance())
                .isEqualByComparingTo("1000.00");
    }
}