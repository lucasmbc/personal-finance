package io.github.lucasmbc.personalfinance.transaction.repository;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import io.github.lucasmbc.personalfinance.category.entity.Category;
import io.github.lucasmbc.personalfinance.category.entity.CategoryType;
import io.github.lucasmbc.personalfinance.config.AbstractIntegrationTest;
import io.github.lucasmbc.personalfinance.support.TestDataFactory;
import io.github.lucasmbc.personalfinance.transaction.entity.Transaction;
import io.github.lucasmbc.personalfinance.transaction.entity.TransactionStatus;
import io.github.lucasmbc.personalfinance.transaction.repository.specification.TransactionSpecifications;
import io.github.lucasmbc.personalfinance.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TransactionRepositoryTest extends AbstractIntegrationTest {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldFindTransactionsByUserId() {
        // Arrange
        User user = TestDataFactory.createUser(
                entityManager,
                "lucas@example.com"
        );

        Account account = TestDataFactory.createAccount(
                entityManager,
                user,
                "Nubank",
                BigDecimal.ZERO
        );

        Category category = TestDataFactory.createCategory(
                entityManager,
                user,
                "Alimentação",
                CategoryType.EXPENSE
        );

        Transaction transaction = new Transaction(
                user,
                account,
                category,
                "Supermercado",
                new BigDecimal("150.00"),
                CategoryType.EXPENSE,
                LocalDate.of(2026, 12, 1),
                null,
                null
        );

        entityManager.persist(transaction);
        entityManager.flush();

        // Act
        Page<Transaction> result =
                transactionRepository.findAllByUser_Id(
                        user.getId(),
                        PageRequest.of(0, 10)
                );

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().getDescription())
                .isEqualTo("Supermercado");
    }

    @Test
    void shouldFilterTransactionsUsingSpecifications() {
        // Arrange
        User user = TestDataFactory.createUser(
                entityManager,
                "lucas@example.com"
        );

        Account account = TestDataFactory.createAccount(
                entityManager,
                user,
                "Nubank",
                BigDecimal.ZERO
        );

        Category expenseCategory = TestDataFactory.createCategory(
                entityManager,
                user,
                "Alimentação",
                CategoryType.EXPENSE
        );

        Category incomeCategory = TestDataFactory.createCategory(
                entityManager,
                user,
                "Salário",
                CategoryType.INCOME
        );

        Transaction expense = new Transaction(
                user,
                account,
                expenseCategory,
                "Compra no supermercado",
                new BigDecimal("200.00"),
                CategoryType.EXPENSE,
                LocalDate.of(2026, 12, 5),
                null,
                null
        );

        expense.complete(LocalDate.of(2026, 12, 5));

        Transaction income = new Transaction(
                user,
                account,
                incomeCategory,
                "Salário mensal",
                new BigDecimal("5000.00"),
                CategoryType.INCOME,
                LocalDate.of(2026, 12, 1),
                null,
                null
        );

        income.complete(LocalDate.of(2026, 12, 1));

        Transaction pendingExpense = new Transaction(
                user,
                account,
                expenseCategory,
                "Compra pendente no mercado",
                new BigDecimal("100.00"),
                CategoryType.EXPENSE,
                LocalDate.of(2026, 12, 7),
                null,
                null
        );

        entityManager.persist(expense);
        entityManager.persist(income);
        entityManager.persist(pendingExpense);
        entityManager.flush();

        TransactionFilter filter = new TransactionFilter(
                account.getId(),
                expenseCategory.getId(),
                CategoryType.EXPENSE,
                TransactionStatus.COMPLETED,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31),
                "supermercado"
        );

        // Act
        Page<Transaction> result = transactionRepository.findAll(
                TransactionSpecifications.withFilters(user.getId(), filter),
                PageRequest.of(
                        0,
                        10,
                        Sort.by(
                                Sort.Order.desc("transactionDate"),
                                Sort.Order.desc("id")
                        )
                )
        );

        // Assert
        assertThat(result.getContent()).hasSize(1);

        Transaction savedTransaction = result.getContent().getFirst();

        assertThat(savedTransaction.getDescription())
                .isEqualTo("Compra no supermercado");
        assertThat(savedTransaction.getType())
                .isEqualTo(CategoryType.EXPENSE);
        assertThat(savedTransaction.getStatus())
                .isEqualTo(TransactionStatus.COMPLETED);
    }

    @Test
    void shouldNotReturnTransactionsFromAnotherUser() {
        // Arrange
        User user1 = TestDataFactory.createUser(
                entityManager,
                "user1@example.com"
        );

        User user2 = TestDataFactory.createUser(
                entityManager,
                "user2@example.com"
        );

        Account account1 = TestDataFactory.createAccount(
                entityManager,
                user1,
                "Conta 1",
                BigDecimal.ZERO
        );

        Account account2 = TestDataFactory.createAccount(
                entityManager,
                user2,
                "Conta 2",
                BigDecimal.ZERO
        );

        Category category1 = TestDataFactory.createCategory(
                entityManager,
                user1,
                "Alimentação",
                CategoryType.EXPENSE
        );

        Category category2 = TestDataFactory.createCategory(
                entityManager,
                user2,
                "Alimentação",
                CategoryType.EXPENSE
        );

        entityManager.persist(new Transaction(
                user1,
                account1,
                category1,
                "Compra do usuário 1",
                new BigDecimal("100.00"),
                CategoryType.EXPENSE,
                LocalDate.now(),
                null,
                null
        ));

        entityManager.persist(new Transaction(
                user2,
                account2,
                category2,
                "Compra do usuário 2",
                new BigDecimal("200.00"),
                CategoryType.EXPENSE,
                LocalDate.now(),
                null,
                null
        ));

        entityManager.flush();

        // Act
        Page<Transaction> result = transactionRepository.findAll(
                TransactionSpecifications.withFilters(user1.getId(), null),
                PageRequest.of(0, 10)
        );

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().getDescription())
                .isEqualTo("Compra do usuário 1");
    }

    @Test
    void shouldReturnEmptyPageWhenNoTransactionMatchesFilters() {
        // Arrange
        User user = TestDataFactory.createUser(
                entityManager,
                "lucas@example.com"
        );

        TransactionFilter filter = new TransactionFilter(
                null,
                null,
                CategoryType.EXPENSE,
                TransactionStatus.COMPLETED,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 31),
                null
        );

        // Act
        Page<Transaction> result = transactionRepository.findAll(
                TransactionSpecifications.withFilters(user.getId(), filter),
                PageRequest.of(0, 10)
        );

        // Assert
        assertThat(result).isEmpty();
        assertThat(result.getTotalElements()).isZero();
    }
}