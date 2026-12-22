package io.github.lucasmbc.personalfinance.account.service;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import io.github.lucasmbc.personalfinance.account.entity.AccountType;
import io.github.lucasmbc.personalfinance.account.repository.AccountRepository;
import io.github.lucasmbc.personalfinance.accountbalance.repository.query.AccountBalanceQueryRepository;
import io.github.lucasmbc.personalfinance.accountbalance.repository.query.projection.AccountBalanceProjection;
import io.github.lucasmbc.personalfinance.common.exception.DuplicateResourceException;
import io.github.lucasmbc.personalfinance.common.exception.ResourceNotFoundException;
import io.github.lucasmbc.personalfinance.common.exception.BusinessException;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AccountBalanceQueryRepository balanceRepository;

    @InjectMocks
    private AccountService accountService;

    private User user;

    private Account account;

    private final UUID userId = UUID.randomUUID();
    private final UUID accountId = UUID.randomUUID();

    private static final String ACCOUNT_NAME = "Main Account";

    private static final BigDecimal INITIAL_BALANCE =
            new BigDecimal("1500.00");

    @BeforeEach
    void setUp() {

        user = new User(
                "John Doe",
                "john@example.com",
                "hashed_password"
        );

        account = new Account(
                user,
                ACCOUNT_NAME,
                AccountType.CHECKING,
                INITIAL_BALANCE,
                "Main account"
        );
    }

    @Test
    @DisplayName("Should create account successfully")
    void create_ShouldCreateAccountSuccessfully() {

        // Given
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        given(accountRepository
                .existsByNameIgnoreCaseAndUser_Id(
                        ACCOUNT_NAME, userId
                ))
                .willReturn(false);

        given(accountRepository.save(any(Account.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // When
        Account result = accountService.create(
                userId,
                ACCOUNT_NAME,
                AccountType.CHECKING,
                INITIAL_BALANCE,
                "Main account"
        );

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getUser()).isEqualTo(user);
        assertThat(result.getName()).isEqualTo(ACCOUNT_NAME);
        assertThat(result.getType()).isEqualTo(AccountType.CHECKING);
        assertThat(result.getInitialBalance()).isEqualByComparingTo(INITIAL_BALANCE);

        then(accountRepository).should()
                .save(any(Account.class));
    }

    @Test
    @DisplayName("Should throw exception when account name already exists")
    void create_ShouldThrowExceptionWhenNameAlreadyExists() {

        // Given
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        given(accountRepository
                .existsByNameIgnoreCaseAndUser_Id(
                        ACCOUNT_NAME, userId
                ))
                .willReturn(true);

        // When
        assertThatThrownBy(() ->
                accountService.create(
                        userId,
                        ACCOUNT_NAME,
                        AccountType.CHECKING,
                        INITIAL_BALANCE,
                        null
                )
        )
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("An account with this name already exists.");

        // Then
        then(accountRepository).should(never())
                .save(any(Account.class));
    }

    @Test
    @DisplayName("Should throw exception when user does not exist")
    void create_ShouldThrowExceptionWhenUserDoesNotExist() {

        // Given
        given(userRepository.findById(userId))
                .willReturn(Optional.empty());

        // When
        assertThatThrownBy(() ->
                accountService.create(
                        userId,
                        ACCOUNT_NAME,
                        AccountType.CHECKING,
                        INITIAL_BALANCE,
                        null
                )
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User not found.");

        // Then
        then(accountRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw exception when user is inactive")
    void create_ShouldThrowExceptionWhenUserIsInactive() {

        // Given
        user.deactivate();

        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // When
        assertThatThrownBy(() ->
                accountService.create(
                        userId,
                        ACCOUNT_NAME,
                        AccountType.CHECKING,
                        INITIAL_BALANCE,
                        null
                )
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Inactive users cannot manage accounts.");

        // Then
        then(accountRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw exception when name is blank")
    void create_ShouldThrowExceptionWhenNameIsBlank() {

        // Given
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // When
        assertThatThrownBy(() ->
                accountService.create(
                        userId,
                        " ",
                        AccountType.CHECKING,
                        INITIAL_BALANCE,
                        null
                )
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Account name is required.");

        // Then
        then(accountRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw exception when type is null")
    void create_ShouldThrowExceptionWhenTypeIsNull() {

        // Given
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // When
        assertThatThrownBy(() ->
                accountService.create(
                        userId,
                        ACCOUNT_NAME,
                        null,
                        INITIAL_BALANCE,
                        null
                )
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Account type is required.");

        // Then
        then(accountRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw exception when initial balance is negative")
    void create_ShouldThrowExceptionWhenInitialBalanceIsNegative() {

        BigDecimal initialBalanceNegative = new BigDecimal("-1");

        // Given
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // When
        assertThatThrownBy(() ->
                accountService.create(
                        userId,
                        ACCOUNT_NAME,
                        AccountType.CHECKING,
                        initialBalanceNegative,
                        null
                )
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Initial balance cannot be negative.");

        // Then
        then(accountRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should find account by id and user id")
    void findById_ShouldReturnAccount() {

        // Given
        given(accountRepository.findByIdAndUser_Id(accountId, userId))
                .willReturn(Optional.of(account));

        // When
        Account result = accountService.findById(accountId, userId);

        // Then
        assertThat(result).isEqualTo(account);

        then(accountRepository).should()
                .findByIdAndUser_Id(accountId, userId);
    }

    @Test
    @DisplayName("Should throw exception when account does not belong to user")
    void findById_ShouldThrowExceptionWhenAccountDoesNotBelongToUser() {

        // Given
        given(accountRepository.findByIdAndUser_Id(accountId, userId))
                .willReturn(Optional.empty());

        // When
        assertThatThrownBy(() ->
                accountService.findById(accountId, userId)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Account not found.");
    }

    @Test
    @DisplayName("Should return all accounts")
    void findAll_ShouldReturnAccounts() {

        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Account> expectedPage = new PageImpl<>(
                List.of(account), pageable, 1
        );

        given(accountRepository.findAllByUser_Id(userId, pageable))
                .willReturn(expectedPage);

        // When
        Page<Account> result = accountService.findAll(userId, pageable);

        // Then
        assertThat(result).isEqualTo(expectedPage);
        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("Should return only active accounts")
    void findAllActive_ShouldReturnActiveAccounts() {

        // Given
        Pageable pageable = PageRequest.of(0, 10);

        Page<Account> expectedPage = new PageImpl<>(
                List.of(account), pageable, 1
        );

        given(accountRepository
                .findAllByUser_IdAndActiveTrue(userId, pageable))
                .willReturn(expectedPage);

        // When
        Page<Account> result = accountService.findAllActive(
                userId, pageable
        );

        // Then
        assertThat(result.getContent()).hasSize(1);

        then(accountRepository).should()
                .findAllByUser_IdAndActiveTrue(userId, pageable);
    }

    @Test
    @DisplayName("Should update account successfully")
    void update_ShouldUpdateAccountSuccessfully() {

        // Given
        String newName = "Savings Account";
        String newDescription = "My savings";

        given(accountRepository
                .findByIdAndUser_IdAndActiveTrue(accountId, userId))
                .willReturn(Optional.of(account));

        given(accountRepository
                .existsByNameIgnoreCaseAndUser_IdAndIdNot(
                        newName, userId, accountId
                ))
                .willReturn(false);

        // When
        Account result = accountService.update(
                accountId,
                userId,
                newName,
                AccountType.SAVINGS,
                newDescription
        );

        // Then
        assertThat(result.getName()).isEqualTo(newName);
        assertThat(result.getType()).isEqualTo(AccountType.SAVINGS);
        assertThat(result.getDescription()).isEqualTo(newDescription);
    }

    @Test
    @DisplayName("Should throw exception when updating to an existing name")
    void update_ShouldThrowExceptionWhenNameAlreadyExists() {

        // Given
        String newName = "Savings Account";

        given(accountRepository
                .findByIdAndUser_IdAndActiveTrue(accountId, userId))
                .willReturn(Optional.of(account));

        given(accountRepository
                .existsByNameIgnoreCaseAndUser_IdAndIdNot(
                        newName, userId, accountId
                ))
                .willReturn(true);

        // When
        assertThatThrownBy(() ->
                accountService.update(
                        accountId,
                        userId,
                        newName,
                        AccountType.SAVINGS,
                        null
                )
        )
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("An account with this name already exists.");

        // Then
        assertThat(account.getName()).isEqualTo(ACCOUNT_NAME);
    }

    @Test
    @DisplayName("Should deactivate account")
    void deactivate_ShouldDeactivateAccount() {

        // Given
        given(accountRepository
                .findByIdAndUser_IdAndActiveTrue(accountId, userId))
                .willReturn(Optional.of(account));

        // When
        accountService.deactivate(accountId, userId);

        // Then
        assertThat(account.isActive()).isFalse();
    }

    @Test
    @DisplayName("Should activate account")
    void activate_ShouldActivateAccount() {

        // Given
        account.deactivate();

        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        given(accountRepository.findByIdAndUser_Id(accountId, userId))
                .willReturn(Optional.of(account));

        // When
        accountService.activate(accountId, userId);

        // Then
        assertThat(account.isActive()).isTrue();
    }

    @Test
    @DisplayName("Should return account balances")
    void findBalances_ShouldReturnAccountBalances() {

        // Given
        AccountBalanceProjection projection =
                new AccountBalanceProjection(
                        accountId,
                        userId,
                        ACCOUNT_NAME,
                        AccountType.CHECKING,
                        "BRL",
                        INITIAL_BALANCE,
                        new BigDecimal("1800.00")
                );

        given(balanceRepository.findAllByUserId(userId))
                .willReturn(List.of(projection));

        // When
        List<AccountBalanceProjection> result =
                accountService.findBalances(userId);

        // Then
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().currentBalance())
                .isEqualByComparingTo("1800.00");
    }

    @Test
    @DisplayName("Should return balance by account id")
    void findBalanceByAccountId_ShouldReturnBalance() {

        // Given
        AccountBalanceProjection projection =
                new AccountBalanceProjection(
                        accountId,
                        userId,
                        ACCOUNT_NAME,
                        AccountType.CHECKING,
                        "BRL",
                        INITIAL_BALANCE,
                        new BigDecimal("1800.00")
                );

        given(balanceRepository.findByAccountId(accountId, userId))
                .willReturn(Optional.of(projection));

        // When
        AccountBalanceProjection result =
                accountService.findBalanceByAccountId(accountId, userId);

        // Then
        assertThat(result.currentBalance())
                .isEqualByComparingTo("1800.00");
    }

    @Test
    @DisplayName("Should throw exception when account balance does not exist")
    void findBalanceByAccountId_ShouldThrowExceptionWhenNotFound() {

        // Given
        given(balanceRepository.findByAccountId(accountId, userId))
                .willReturn(Optional.empty());

        // When
        assertThatThrownBy(() ->
                accountService.findBalanceByAccountId(accountId, userId)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Account balance not found.");
    }
}