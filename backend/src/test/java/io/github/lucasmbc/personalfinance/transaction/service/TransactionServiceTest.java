package io.github.lucasmbc.personalfinance.transaction.service;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import io.github.lucasmbc.personalfinance.account.repository.AccountRepository;
import io.github.lucasmbc.personalfinance.accountbalance.service.AccountBalanceService;
import io.github.lucasmbc.personalfinance.category.entity.Category;
import io.github.lucasmbc.personalfinance.category.entity.CategoryType;
import io.github.lucasmbc.personalfinance.category.repository.CategoryRepository;
import io.github.lucasmbc.personalfinance.common.exception.BusinessException;
import io.github.lucasmbc.personalfinance.common.exception.ResourceNotFoundException;
import io.github.lucasmbc.personalfinance.transaction.entity.Transaction;
import io.github.lucasmbc.personalfinance.transaction.entity.TransactionStatus;
import io.github.lucasmbc.personalfinance.transaction.repository.TransactionFilter;
import io.github.lucasmbc.personalfinance.transaction.repository.TransactionRepository;
import io.github.lucasmbc.personalfinance.user.entity.User;
import io.github.lucasmbc.personalfinance.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AccountBalanceService accountBalanceService;

    @InjectMocks
    private TransactionService transactionService;

    private User user;
    private Account account;
    private Category category;
    private Transaction transaction;

    private final UUID userId = UUID.randomUUID();
    private final UUID accountId = UUID.randomUUID();
    private final UUID categoryId = UUID.randomUUID();
    private final UUID transactionId = UUID.randomUUID();

    private final BigDecimal amount = new BigDecimal("150.00");

    private final LocalDate transactionDate =
            LocalDate.of(2026, 12, 10);

    @BeforeEach
    void setUp() {
        user = new User(
                "John Doe",
                "john@example.com",
                "hashed_password"
        );

        account = new Account(
                user,
                "Checking Account",
                null,
                BigDecimal.ZERO,
                "Main account"
        );

        category = new Category(
                user,
                "Food",
                CategoryType.EXPENSE,
                "Food expenses",
                "#FF5733",
                "utensils"
        );

        transaction = new Transaction(
                user,
                account,
                category,
                "Supermarket",
                amount,
                CategoryType.EXPENSE,
                transactionDate,
                null,
                "Weekly groceries"
        );
    }

    @Test
    @DisplayName("Should return created transaction")
    void create_ShouldReturnCreatedTransaction() {
        // Arrange
        mockValidTransactionDependencies();

        given(transactionRepository.save(any(Transaction.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // Act
        Transaction result = transactionService.create(
                userId,
                accountId,
                categoryId,
                "  Supermarket  ",
                amount,
                CategoryType.EXPENSE,
                transactionDate,
                null,
                "Weekly groceries"
        );

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getDescription()).isEqualTo("Supermarket");
        assertThat(result.getAmount()).isEqualByComparingTo(amount);
        assertThat(result.getType()).isEqualTo(CategoryType.EXPENSE);
        assertThat(result.getStatus()).isEqualTo(TransactionStatus.PENDING);
        assertThat(result.getUser()).isEqualTo(user);
        assertThat(result.getAccount()).isEqualTo(account);
        assertThat(result.getCategory()).isEqualTo(category);

        then(transactionRepository).should().save(any(Transaction.class));
    }

    @Test
    @DisplayName("Should throw when user does not exist")
    void create_ShouldThrowWhenUserDoesNotExist() {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> transactionService.create(
                userId,
                accountId,
                categoryId,
                "Supermarket",
                amount,
                CategoryType.EXPENSE,
                transactionDate,
                null,
                null
        )).isInstanceOf(ResourceNotFoundException.class);

        then(transactionRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when user is inactive")
    void create_ShouldThrowWhenUserIsInactive() {
        // Arrange
        user.deactivate();

        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // Act & Assert
        assertThatThrownBy(() -> transactionService.create(
                userId,
                accountId,
                categoryId,
                "Supermarket",
                amount,
                CategoryType.EXPENSE,
                transactionDate,
                null,
                null
        )).isInstanceOf(BusinessException.class);

        then(accountRepository).shouldHaveNoInteractions();
        then(categoryRepository).shouldHaveNoInteractions();
        then(transactionRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when account does not exist or belongs to another user")
    void create_ShouldThrowWhenAccountDoesNotExistOrBelongsToAnotherUser() {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        given(accountRepository.findByIdAndUser_IdAndActiveTrue(
                accountId, userId
        )).willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> transactionService.create(
                userId,
                accountId,
                categoryId,
                "Supermarket",
                amount,
                CategoryType.EXPENSE,
                transactionDate,
                null,
                null
        )).isInstanceOf(ResourceNotFoundException.class);

        then(categoryRepository).shouldHaveNoInteractions();
        then(transactionRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when category does not exist or belongs to another user")
    void create_ShouldThrowWhenCategoryDoesNotExistOrBelongsToAnotherUser() {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        given(accountRepository.findByIdAndUser_IdAndActiveTrue(
                accountId, userId
        )).willReturn(Optional.of(account));

        given(categoryRepository.findByIdAndUser_IdAndActiveTrue(
                categoryId, userId
        )).willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> transactionService.create(
                userId,
                accountId,
                categoryId,
                "Supermarket",
                amount,
                CategoryType.EXPENSE,
                transactionDate,
                null,
                null
        )).isInstanceOf(ResourceNotFoundException.class);

        then(transactionRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when category type does not match transaction type")
    void create_ShouldThrowWhenCategoryTypeDoesNotMatchTransactionType() {
        // Arrange
        mockValidTransactionDependencies();

        // Act & Assert
        assertThatThrownBy(() -> transactionService.create(
                userId,
                accountId,
                categoryId,
                "Salary",
                amount,
                CategoryType.INCOME,
                transactionDate,
                null,
                null
        ))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Category type does not match transaction type.");

        then(transactionRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when description is blank")
    void create_ShouldThrowWhenDescriptionIsBlank() {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        assertThatThrownBy(() -> transactionService.create(
                userId,
                accountId,
                categoryId,
                "   ",
                amount,
                CategoryType.EXPENSE,
                transactionDate,
                null,
                null
        ))
                .isInstanceOf(BusinessException.class);

        then(transactionRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when amount is zero")
    void create_ShouldThrowWhenAmountIsZero() {
        assertInvalidAmount(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Should throw when amount is negative")
    void create_ShouldThrowWhenAmountIsNegative() {
        assertInvalidAmount(new BigDecimal("-10.00"));
    }

    @Test
    @DisplayName("Should throw when amount is null")
    void create_ShouldThrowWhenAmountIsNull() {
        assertInvalidAmount(null);
    }

    @Test
    @DisplayName("Should throw when type is null")
    void create_ShouldThrowWhenTypeIsNull() {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // Act & Assert
        assertThatThrownBy(() -> transactionService.create(
                userId,
                accountId,
                categoryId,
                "Supermarket",
                amount,
                null,
                transactionDate,
                null,
                null
        )).isInstanceOf(BusinessException.class);

        then(transactionRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when transaction date is null")
    void create_ShouldThrowWhenTransactionDateIsNull() {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // Act & Assert
        assertThatThrownBy(() -> transactionService.create(
                userId,
                accountId,
                categoryId,
                "Supermarket",
                amount,
                CategoryType.EXPENSE,
                null,
                null,
                null
        )).isInstanceOf(BusinessException.class);

        then(transactionRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when due date is before transaction date")
    void create_ShouldThrowWhenDueDateIsBeforeTransactionDate() {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        LocalDate dueDate = transactionDate.minusDays(1);

        // Act & Assert
        assertThatThrownBy(() -> transactionService.create(
                userId,
                accountId,
                categoryId,
                "Supermarket",
                amount,
                CategoryType.EXPENSE,
                transactionDate,
                dueDate,
                null
        ))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Due date cannot be before transaction date.");

        then(transactionRepository).shouldHaveNoInteractions();
    }

    // ==============================
    // FIND BY ID
    // ==============================

    @Test
    @DisplayName("Should return transaction")
    void findById_ShouldReturnTransaction() {
        // Arrange
        given(transactionRepository.findByIdAndUser_Id(
                transactionId, userId
        )).willReturn(Optional.of(transaction));

        // Act
        Transaction result = transactionService.findById(
                transactionId, userId
        );

        // Assert
        assertThat(result).isEqualTo(transaction);
    }

    @Test
    @DisplayName("Should throw when transaction does not exist or belongs to another user")
    void findById_ShouldThrowWhenTransactionDoesNotExistOrBelongsToAnotherUser() {
        // Arrange
        given(transactionRepository.findByIdAndUser_Id(
                transactionId, userId
        )).willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() ->
                transactionService.findById(transactionId, userId)
        ).isInstanceOf(ResourceNotFoundException.class);
    }

    // ==============================
    // FIND ALL
    // ==============================

    @Test
    @DisplayName("Should return paged transactions")
    void findAll_ShouldReturnPagedTransactions() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        Page<Transaction> expectedPage =
                new PageImpl<>(List.of(transaction));

        given(transactionRepository.findAllByUser_Id(userId, pageable))
                .willReturn(expectedPage);

        // Act
        Page<Transaction> result =
                transactionService.findAll(userId, pageable);

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst()).isEqualTo(transaction);
    }

    // ==============================
    // FIND ALL BY STATUS
    // ==============================

    @Test
    @DisplayName("Should return paged transactions by status")
    void findAllByStatus_ShouldReturnPagedTransactions() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        Page<Transaction> expectedPage =
                new PageImpl<>(List.of(transaction));

        given(transactionRepository.findAllByUser_IdAndStatus(
                userId, TransactionStatus.PENDING, pageable
        )).willReturn(expectedPage);

        // Act
        Page<Transaction> result = transactionService.findAllByStatus(
                userId,
                TransactionStatus.PENDING,
                pageable
        );

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst()).isEqualTo(transaction);
    }

    @Test
    @DisplayName("Should throw when status is null")
    void findAllByStatus_ShouldThrowWhenStatusIsNull() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        // Act & Assert
        assertThatThrownBy(() ->
                transactionService.findAllByStatus(userId, null, pageable)
        ).isInstanceOf(BusinessException.class);

        then(transactionRepository).shouldHaveNoInteractions();
    }

    // ==============================
    // FIND ALL WITH FILTERS
    // ==============================

    @Test
    @DisplayName("Should return filtered transactions")
    void findAllWithFilters_ShouldReturnFilteredTransactions() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        TransactionFilter filter = new TransactionFilter(
                accountId,
                categoryId,
                CategoryType.EXPENSE,
                TransactionStatus.PENDING,
                transactionDate.minusDays(10),
                transactionDate,
                "Supermarket"
        );

        Page<Transaction> expectedPage =
                new PageImpl<>(List.of(transaction));

        given(transactionRepository.findAll(
                any(Specification.class),
                eq(pageable)
        )).willReturn(expectedPage);

        // Act
        Page<Transaction> result =
                transactionService.findAllWithFilters(
                        userId,
                        filter,
                        pageable
                );

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst()).isEqualTo(transaction);

        then(transactionRepository).should().findAll(
                any(Specification.class),
                eq(pageable)
        );
    }

    @Test
    @DisplayName("Should throw when start date is after end date")
    void findAllWithFilters_ShouldThrowWhenStartDateIsAfterEndDate() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        TransactionFilter filter = new TransactionFilter(
                null,
                null,
                null,
                null,
                transactionDate.plusDays(10),
                transactionDate,
                null
        );

        // Act & Assert
        assertThatThrownBy(() ->
                transactionService.findAllWithFilters(
                        userId, filter, pageable
                )
        ).isInstanceOf(BusinessException.class);

        then(transactionRepository).shouldHaveNoInteractions();
    }

    // ==============================
    // COMPLETE
    // ==============================

    @Test
    @DisplayName("Should validate available balance when completing an expense")
    void complete_ShouldValidateBalanceWhenTransactionIsExpense() {
        // Arrange
        LocalDate paymentDate = LocalDate.now();

        given(transactionRepository.findByIdAndUser_Id(transactionId, userId))
                .willReturn(Optional.of(transaction));

        // Act
        transactionService.complete(transactionId, userId, paymentDate);

        // Assert
        then(accountBalanceService).should()
                .validateAvailableBalance(
                        transaction.getAccount().getId(),
                        userId,
                        transaction.getAmount()
                );
    }

    @Test
    @DisplayName("Should not validate available balance when completing an income")
    void complete_ShouldNotValidateBalanceWhenTransactionIsIncome() {
        // Arrange
        LocalDate paymentDate = LocalDate.now();

        Transaction transactionIncome = new Transaction(
                user,
                account,
                category,
                "Supermarket",
                amount,
                CategoryType.INCOME,
                transactionDate,
                null,
                "Weekly groceries"
        );

        given(transactionRepository.findByIdAndUser_Id(transactionId, userId))
                .willReturn(Optional.of(transactionIncome));

        // Act
        transactionService.complete(transactionId, userId, paymentDate);

        // Assert
        then(accountBalanceService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should complete pending transaction")
    void complete_ShouldCompletePendingTransaction() {
        // Arrange
        given(transactionRepository.findByIdAndUser_Id(
                transactionId, userId
        )).willReturn(Optional.of(transaction));

        LocalDate paymentDate = transactionDate.plusDays(2);

        // Act
        Transaction result = transactionService.complete(
                transactionId,
                userId,
                paymentDate
        );

        // Assert
        assertThat(result.getStatus())
                .isEqualTo(TransactionStatus.COMPLETED);

        assertThat(result.getPaymentDate()).isEqualTo(paymentDate);
    }

    @Test
    @DisplayName("Should throw when payment date is null")
    void complete_ShouldThrowWhenPaymentDateIsNull() {
        // Arrange
        given(transactionRepository.findByIdAndUser_Id(
                transactionId, userId
        )).willReturn(Optional.of(transaction));

        // Act & Assert
        assertThatThrownBy(() ->
                transactionService.complete(transactionId, userId, null)
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Payment date is required.");

        assertThat(transaction.getStatus())
                .isEqualTo(TransactionStatus.PENDING);
    }

    @Test
    @DisplayName("Should throw when transaction is already completed")
    void complete_ShouldThrowWhenTransactionIsAlreadyCompleted() {
        // Arrange
        transaction.complete(transactionDate);

        given(transactionRepository.findByIdAndUser_Id(
                transactionId, userId
        )).willReturn(Optional.of(transaction));

        // Act & Assert
        assertThatThrownBy(() ->
                transactionService.complete(
                        transactionId,
                        userId,
                        transactionDate.plusDays(1)
                )
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Only pending transactions can be completed.");
    }

    @Test
    @DisplayName("Should throw when transaction is cancelled")
    void complete_ShouldThrowWhenTransactionIsCancelled() {
        // Arrange
        transaction.cancel("Incorrect transaction");

        given(transactionRepository.findByIdAndUser_Id(
                transactionId, userId
        )).willReturn(Optional.of(transaction));

        // Act & Assert
        assertThatThrownBy(() ->
                transactionService.complete(
                        transactionId,
                        userId,
                        transactionDate.plusDays(1)
                )
        ).isInstanceOf(BusinessException.class);
    }

    // ==============================
    // CANCEL
    // ==============================

    @Test
    @DisplayName("Should cancel pending transaction")
    void cancel_ShouldCancelPendingTransaction() {
        // Arrange
        given(transactionRepository.findByIdAndUser_Id(
                transactionId, userId
        )).willReturn(Optional.of(transaction));

        // Act
        Transaction result = transactionService.cancel(
                transactionId,
                userId,
                "Incorrect transaction"
        );

        // Assert
        assertThat(result.getStatus())
                .isEqualTo(TransactionStatus.CANCELLED);

        assertThat(result.getCancellationReason())
                .isEqualTo("Incorrect transaction");

        assertThat(result.getCancelledAt()).isNotNull();
    }

    @Test
    @DisplayName("Should throw when transaction is already completed")
    void cancel_ShouldThrowWhenTransactionIsAlreadyCompleted() {
        // Arrange
        transaction.complete(transactionDate);

        given(transactionRepository.findByIdAndUser_Id(
                transactionId, userId
        )).willReturn(Optional.of(transaction));

        // Act & Assert
        assertThatThrownBy(() ->
                transactionService.cancel(
                        transactionId,
                        userId,
                        "Incorrect transaction"
                )
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Only pending transactions can be cancelled.");
    }

    @Test
    @DisplayName("Should throw when transaction is already cancelled")
    void cancel_ShouldThrowWhenTransactionIsAlreadyCancelled() {
        // Arrange
        transaction.cancel("First cancellation");

        given(transactionRepository.findByIdAndUser_Id(
                transactionId, userId
        )).willReturn(Optional.of(transaction));

        // Act & Assert
        assertThatThrownBy(() ->
                transactionService.cancel(
                        transactionId,
                        userId,
                        "Second cancellation"
                )
        ).isInstanceOf(BusinessException.class);
    }

    // ==============================
    // HELPERS
    // ==============================

    private void mockValidTransactionDependencies() {
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        given(accountRepository.findByIdAndUser_IdAndActiveTrue(
                accountId, userId
        )).willReturn(Optional.of(account));

        given(categoryRepository.findByIdAndUser_IdAndActiveTrue(
                categoryId, userId
        )).willReturn(Optional.of(category));
    }

    private void assertInvalidAmount(BigDecimal invalidAmount) {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // Act & Assert
        assertThatThrownBy(() -> transactionService.create(
                userId,
                accountId,
                categoryId,
                "Supermarket",
                invalidAmount,
                CategoryType.EXPENSE,
                transactionDate,
                null,
                null
        )).isInstanceOf(BusinessException.class);

        then(transactionRepository).shouldHaveNoInteractions();
    }
}