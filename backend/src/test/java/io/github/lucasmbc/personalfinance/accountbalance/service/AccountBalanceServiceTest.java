package io.github.lucasmbc.personalfinance.accountbalance.service;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import io.github.lucasmbc.personalfinance.account.repository.AccountRepository;
import io.github.lucasmbc.personalfinance.accountbalance.repository.query.AccountBalanceQueryRepository;
import io.github.lucasmbc.personalfinance.accountbalance.repository.query.projection.AccountBalanceProjection;
import io.github.lucasmbc.personalfinance.common.exception.BusinessException;
import io.github.lucasmbc.personalfinance.common.exception.ResourceNotFoundException;
import io.github.lucasmbc.personalfinance.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.inOrder;

@ExtendWith(MockitoExtension.class)
class AccountBalanceServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountBalanceQueryRepository accountBalanceQueryRepository;

    @InjectMocks
    private AccountBalanceService accountBalanceService;

    private Account account;
    private AccountBalanceProjection balanceProjection;

    private final UUID userId = UUID.randomUUID();
    private final UUID accountId = UUID.randomUUID();

    private final BigDecimal initialBalance = new BigDecimal("1000.00");
    private final BigDecimal currentBalance = new BigDecimal("750.00");

    @BeforeEach
    void setUp() {
        User user = new User(
                "John Doe",
                "john@example.com",
                "hashed_password"
        );

        account = new Account(
                user,
                "Checking Account",
                null,
                initialBalance,
                "Main account"
        );

        balanceProjection = new AccountBalanceProjection(
                accountId,
                userId,
                "Checking Account",
                null,
                "BRL",
                initialBalance,
                currentBalance
        );
    }

    // ==============================
    // FIND ALL BY USER ID
    // ==============================

    @Test
    @DisplayName("Should return account balances")
    void findAllByUserId_ShouldReturnAccountBalances() {
        // Arrange
        List<AccountBalanceProjection> expectedBalances =
                List.of(balanceProjection);

        given(accountBalanceQueryRepository.findAllByUserId(userId))
                .willReturn(expectedBalances);

        // Act
        List<AccountBalanceProjection> result =
                accountBalanceService.findAllByUserId(userId);

        // Assert
        assertThat(result)
                .hasSize(1)
                .containsExactly(balanceProjection);

        then(accountBalanceQueryRepository)
                .should()
                .findAllByUserId(userId);
    }

    @Test
    @DisplayName("Should return empty list when user has no accounts")
    void findAllByUserId_ShouldReturnEmptyListWhenUserHasNoAccounts() {
        // Arrange
        given(accountBalanceQueryRepository.findAllByUserId(userId))
                .willReturn(List.of());

        // Act
        List<AccountBalanceProjection> result =
                accountBalanceService.findAllByUserId(userId);

        // Assert
        assertThat(result).isEmpty();
    }

    // ==============================
    // FIND BY ACCOUNT ID
    // ==============================

    @Test
    @DisplayName("Should return account balance")
    void findByAccountId_ShouldReturnAccountBalance() {
        // Arrange
        given(accountBalanceQueryRepository.findByAccountId(
                accountId, userId
        )).willReturn(Optional.of(balanceProjection));

        // Act
        AccountBalanceProjection result =
                accountBalanceService.findByAccountId(accountId, userId);

        // Assert
        assertThat(result).isEqualTo(balanceProjection);
        assertThat(result.currentBalance())
                .isEqualByComparingTo(currentBalance);
    }

    @Test
    @DisplayName("Should throw when balance does not exist")
    void findByAccountId_ShouldThrowWhenBalanceDoesNotExist() {
        // Arrange
        given(accountBalanceQueryRepository.findByAccountId(
                accountId, userId
        )).willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() ->
                accountBalanceService.findByAccountId(accountId, userId)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Account balance not found.");
    }

    // ==============================
    // VALIDATE AVAILABLE BALANCE
    // ==============================

    @Test
    @DisplayName("Should throw when balance is sufficient")
    void validateAvailableBalance_ShouldNotThrowWhenBalanceIsSufficient() {
        // Arrange
        BigDecimal amount = new BigDecimal("500.00");

        given(accountRepository.findByIdAndUser_IdAndActiveTrueForUpdate(
                accountId, userId
        )).willReturn(Optional.of(account));

        given(accountBalanceQueryRepository.findByAccountId(
                accountId, userId
        )).willReturn(Optional.of(balanceProjection));

        // Act & Assert
        accountBalanceService.validateAvailableBalance(
                accountId,
                userId,
                amount
        );

        then(accountRepository)
                .should()
                .findByIdAndUser_IdAndActiveTrueForUpdate(accountId, userId);

        then(accountBalanceQueryRepository)
                .should()
                .findByAccountId(accountId, userId);
    }

    @Test
    @DisplayName("Should allow amount equal to current balance")
    void validateAvailableBalance_ShouldAllowAmountEqualToCurrentBalance() {
        // Arrange
        given(accountRepository.findByIdAndUser_IdAndActiveTrueForUpdate(
                accountId, userId
        )).willReturn(Optional.of(account));

        given(accountBalanceQueryRepository.findByAccountId(
                accountId, userId
        )).willReturn(Optional.of(balanceProjection));

        // Act & Assert
        accountBalanceService.validateAvailableBalance(
                accountId,
                userId,
                currentBalance
        );

        then(accountBalanceQueryRepository)
                .should()
                .findByAccountId(accountId, userId);
    }

    @Test
    @DisplayName("Should throw when balance is insufficient")
    void validateAvailableBalance_ShouldThrowWhenBalanceIsInsufficient() {
        // Arrange
        BigDecimal amount = new BigDecimal("800.00");

        given(accountRepository.findByIdAndUser_IdAndActiveTrueForUpdate(
                accountId, userId
        )).willReturn(Optional.of(account));

        given(accountBalanceQueryRepository.findByAccountId(
                accountId, userId
        )).willReturn(Optional.of(balanceProjection));

        // Act & Assert
        assertThatThrownBy(() ->
                accountBalanceService.validateAvailableBalance(
                        accountId,
                        userId,
                        amount
                )
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage(
                        "Insufficient balance. Available balance: 750.00"
                );
    }

    @Test
    @DisplayName("Should throw when account does not exist")
    void validateAvailableBalance_ShouldThrowWhenAccountDoesNotExist() {
        // Arrange
        given(accountRepository.findByIdAndUser_IdAndActiveTrueForUpdate(
                accountId, userId
        )).willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() ->
                accountBalanceService.validateAvailableBalance(
                        accountId,
                        userId,
                        new BigDecimal("100.00")
                )
        ).isInstanceOf(ResourceNotFoundException.class);

        then(accountBalanceQueryRepository)
                .shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when amount is zero")
    void validateAvailableBalance_ShouldThrowWhenAmountIsZero() {
        assertInvalidAmount(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Should throw when amount is negative")
    void validateAvailableBalance_ShouldThrowWhenAmountIsNegative() {
        assertInvalidAmount(new BigDecimal("-100.00"));
    }

    @Test
    @DisplayName("Should throw when amount is null")
    void validateAvailableBalance_ShouldThrowWhenAmountIsNull() {
        assertInvalidAmount(null);
    }

    // ==============================
    // LOCKING ORDER
    // ==============================

    @Test
    @DisplayName("Should lock account before querying balance")
    void validateAvailableBalance_ShouldLockAccountBeforeQueryingBalance() {
        // Arrange
        given(accountRepository.findByIdAndUser_IdAndActiveTrueForUpdate(
                accountId, userId
        )).willReturn(Optional.of(account));

        given(accountBalanceQueryRepository.findByAccountId(
                accountId, userId
        )).willReturn(Optional.of(balanceProjection));

        // Act
        accountBalanceService.validateAvailableBalance(
                accountId,
                userId,
                new BigDecimal("100.00")
        );

        // Assert
        InOrder inOrder = inOrder(
                accountRepository,
                accountBalanceQueryRepository
        );

        inOrder.verify(accountRepository)
                .findByIdAndUser_IdAndActiveTrueForUpdate(accountId, userId);

        inOrder.verify(accountBalanceQueryRepository)
                .findByAccountId(accountId, userId);
    }

    // ==============================
    // HELPERS
    // ==============================

    private void assertInvalidAmount(BigDecimal invalidAmount) {
        // Act & Assert
        assertThatThrownBy(() ->
                accountBalanceService.validateAvailableBalance(
                        accountId,
                        userId,
                        invalidAmount
                )
        ).isInstanceOf(BusinessException.class);

        then(accountRepository)
                .shouldHaveNoInteractions();

        then(accountBalanceQueryRepository)
                .shouldHaveNoInteractions();
    }

}