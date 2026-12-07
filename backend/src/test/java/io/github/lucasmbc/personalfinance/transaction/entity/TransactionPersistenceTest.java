package io.github.lucasmbc.personalfinance.transaction.entity;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import io.github.lucasmbc.personalfinance.account.entity.AccountType;
import io.github.lucasmbc.personalfinance.category.entity.Category;
import io.github.lucasmbc.personalfinance.category.entity.CategoryType;
import io.github.lucasmbc.personalfinance.config.AbstractIntegrationTest;
import io.github.lucasmbc.personalfinance.user.entity.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TransactionPersistenceTest extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistCompletedExpense() {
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
                new BigDecimal("2000.00"),
                null
        );

        Category category = new Category(
                user,
                "Alimentação",
                CategoryType.EXPENSE,
                null,
                null,
                null
        );

        entityManager.persist(account);
        entityManager.persist(category);

        Transaction transaction = new Transaction(
                user,
                account,
                category,
                "Compra no supermercado",
                new BigDecimal("250.00"),
                CategoryType.EXPENSE,
                LocalDate.of(2026, 12, 1),
                null,
                "Compras do mês"
        );

        transaction.complete(LocalDate.of(2026, 12, 1));

        // Act
        entityManager.persist(transaction);
        entityManager.flush();
        entityManager.clear();

        Transaction savedTransaction =
                entityManager.find(Transaction.class, transaction.getId());

        // Assert
        assertThat(savedTransaction).isNotNull();
        assertThat(savedTransaction.getAmount())
                .isEqualByComparingTo("250.00");
        assertThat(savedTransaction.getType()).isEqualTo(CategoryType.EXPENSE);
        assertThat(savedTransaction.getStatus())
                .isEqualTo(TransactionStatus.COMPLETED);
        assertThat(savedTransaction.getPaymentDate())
                .isEqualTo(LocalDate.of(2026, 12, 1));
    }

    @Test
    void shouldNotPersistTransactionWithCategoryOfDifferentType() {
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
                BigDecimal.ZERO,
                null
        );

        Category incomeCategory = new Category(
                user,
                "Salário",
                CategoryType.INCOME,
                null,
                null,
                null
        );

        entityManager.persist(account);
        entityManager.persist(incomeCategory);

        Transaction transaction = new Transaction(
                user,
                account,
                incomeCategory,
                "Compra no supermercado",
                new BigDecimal("100.00"),
                CategoryType.EXPENSE,
                LocalDate.now(),
                null,
                null
        );

        // Act & Assert
        entityManager.persist(transaction);

        assertThatThrownBy(() -> entityManager.flush())
                .isInstanceOf(PersistenceException.class);
    }
}