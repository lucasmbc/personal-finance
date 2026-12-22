package io.github.lucasmbc.personalfinance.transfer.service;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import io.github.lucasmbc.personalfinance.account.repository.AccountRepository;
import io.github.lucasmbc.personalfinance.accountbalance.service.AccountBalanceService;
import io.github.lucasmbc.personalfinance.common.exception.BusinessException;
import io.github.lucasmbc.personalfinance.common.exception.ResourceNotFoundException;
import io.github.lucasmbc.personalfinance.transfer.entity.Transfer;
import io.github.lucasmbc.personalfinance.transfer.entity.TransferStatus;
import io.github.lucasmbc.personalfinance.transfer.repository.TransferRepository;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private TransferRepository transferRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AccountBalanceService accountBalanceService;

    @InjectMocks
    private TransferService transferService;

    private User user;
    private Account sourceAccount;
    private Account destinationAccount;
    private Transfer transfer;

    private final UUID userId = UUID.randomUUID();
    private final UUID sourceAccountId = UUID.randomUUID();
    private final UUID destinationAccountId = UUID.randomUUID();
    private final UUID transferId = UUID.randomUUID();

    private final BigDecimal amount = new BigDecimal("150.00");

    private final LocalDate transferDate =
            LocalDate.of(2026, 12, 10);

    @BeforeEach
    void setUp() {
        user = new User(
                "John Doe",
                "john@example.com",
                "hashed_password"
        );

        sourceAccount = new Account(
                user,
                "Checking Account",
                null,
                BigDecimal.ZERO,
                "Main account"
        );

        destinationAccount = new Account(
                user,
                "Savings Account",
                null,
                BigDecimal.ZERO,
                "Savings account"
        );

        // Define os IDs gerados pelo banco para os testes unitários.
        ReflectionTestUtils.setField(sourceAccount, "id", sourceAccountId);
        ReflectionTestUtils.setField(destinationAccount, "id", destinationAccountId);

        transfer = new Transfer(
                user,
                sourceAccount,
                destinationAccount,
                amount,
                transferDate,
                "Monthly savings",
                TransferStatus.PENDING
        );

        ReflectionTestUtils.setField(transfer, "id", transferId);
    }

    // ==============================
    // CREATE
    // ==============================

    @Test
    @DisplayName("Should create completed transfer and validate source account balance")
    void create_ShouldReturnCompletedTransferAndValidateBalance() {
        // Arrange
        mockValidTransferDependencies();

        given(transferRepository.save(any(Transfer.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // Act
        Transfer result = transferService.create(
                userId,
                sourceAccountId,
                destinationAccountId,
                amount,
                transferDate,
                "Monthly savings"
        );

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getUser()).isEqualTo(user);
        assertThat(result.getSourceAccount()).isEqualTo(sourceAccount);
        assertThat(result.getDestinationAccount()).isEqualTo(destinationAccount);
        assertThat(result.getAmount()).isEqualByComparingTo(amount);
        assertThat(result.getTransferDate()).isEqualTo(transferDate);
        assertThat(result.getDescription()).isEqualTo("Monthly savings");
        assertThat(result.getStatus()).isEqualTo(TransferStatus.COMPLETED);

        then(transferRepository).should().save(any(Transfer.class));

        then(accountBalanceService).should()
                .validateAvailableBalance(sourceAccountId, userId, amount);
    }

    @Test
    @DisplayName("Should create pending transfer without validating balance")
    void create_ShouldReturnPendingTransferWithoutValidatingBalance() {
        // Arrange
        mockValidTransferDependencies();

        given(transferRepository.save(any(Transfer.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // Act
        Transfer result = transferService.create(
                userId,
                sourceAccountId,
                destinationAccountId,
                amount,
                transferDate,
                "Monthly savings",
                TransferStatus.PENDING
        );

        // Assert
        assertThat(result.getStatus()).isEqualTo(TransferStatus.PENDING);

        then(transferRepository).should().save(any(Transfer.class));

        then(accountBalanceService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when user does not exist")
    void create_ShouldThrowWhenUserDoesNotExist() {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> transferService.create(
                userId,
                sourceAccountId,
                destinationAccountId,
                amount,
                transferDate,
                "Monthly savings"
        )).isInstanceOf(ResourceNotFoundException.class);

        then(accountRepository).shouldHaveNoInteractions();
        then(transferRepository).shouldHaveNoInteractions();
        then(accountBalanceService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when user is inactive")
    void create_ShouldThrowWhenUserIsInactive() {
        // Arrange
        user.deactivate();

        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // Act & Assert
        assertThatThrownBy(() -> transferService.create(
                userId,
                sourceAccountId,
                destinationAccountId,
                amount,
                transferDate,
                "Monthly savings"
        )).isInstanceOf(BusinessException.class);

        then(accountRepository).shouldHaveNoInteractions();
        then(transferRepository).shouldHaveNoInteractions();
        then(accountBalanceService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when source account does not exist or is inactive")
    void create_ShouldThrowWhenSourceAccountDoesNotExist() {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        given(accountRepository.findByIdAndUser_IdAndActiveTrue(
                sourceAccountId, userId
        )).willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> transferService.create(
                userId,
                sourceAccountId,
                destinationAccountId,
                amount,
                transferDate,
                "Monthly savings"
        )).isInstanceOf(ResourceNotFoundException.class);

        then(transferRepository).shouldHaveNoInteractions();
        then(accountBalanceService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when destination account does not exist or is inactive")
    void create_ShouldThrowWhenDestinationAccountDoesNotExist() {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        given(accountRepository.findByIdAndUser_IdAndActiveTrue(
                sourceAccountId, userId
        )).willReturn(Optional.of(sourceAccount));

        given(accountRepository.findByIdAndUser_IdAndActiveTrue(
                destinationAccountId, userId
        )).willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> transferService.create(
                userId,
                sourceAccountId,
                destinationAccountId,
                amount,
                transferDate,
                "Monthly savings"
        )).isInstanceOf(ResourceNotFoundException.class);

        then(transferRepository).shouldHaveNoInteractions();
        then(accountBalanceService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when source and destination accounts are the same")
    void create_ShouldThrowWhenAccountsAreTheSame() {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // Act & Assert
        assertThatThrownBy(() -> transferService.create(
                userId,
                sourceAccountId,
                sourceAccountId,
                amount,
                transferDate,
                "Monthly savings"
        )).isInstanceOf(BusinessException.class);

        then(accountRepository).shouldHaveNoInteractions();
        then(transferRepository).shouldHaveNoInteractions();
        then(accountBalanceService).shouldHaveNoInteractions();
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
    @DisplayName("Should throw when transfer date is null")
    void create_ShouldThrowWhenTransferDateIsNull() {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // Act & Assert
        assertThatThrownBy(() -> transferService.create(
                userId,
                sourceAccountId,
                destinationAccountId,
                amount,
                null,
                "Monthly savings"
        )).isInstanceOf(BusinessException.class);

        then(transferRepository).shouldHaveNoInteractions();
        then(accountBalanceService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when status is null")
    void create_ShouldThrowWhenStatusIsNull() {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // Act & Assert
        assertThatThrownBy(() -> transferService.create(
                userId,
                sourceAccountId,
                destinationAccountId,
                amount,
                transferDate,
                "Monthly savings",
                null
        )).isInstanceOf(BusinessException.class);

        then(transferRepository).shouldHaveNoInteractions();
        then(accountBalanceService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when creating transfer with cancelled status")
    void create_ShouldThrowWhenStatusIsCancelled() {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // Act & Assert
        assertThatThrownBy(() -> transferService.create(
                userId,
                sourceAccountId,
                destinationAccountId,
                amount,
                transferDate,
                "Monthly savings",
                TransferStatus.CANCELLED
        )).isInstanceOf(BusinessException.class);

        then(transferRepository).shouldHaveNoInteractions();
        then(accountBalanceService).shouldHaveNoInteractions();
    }

    // ==============================
    // FIND BY ID
    // ==============================

    @Test
    @DisplayName("Should return transfer")
    void findById_ShouldReturnTransfer() {
        // Arrange
        given(transferRepository.findByIdAndUser_Id(
                transferId, userId
        )).willReturn(Optional.of(transfer));

        // Act
        Transfer result = transferService.findById(transferId, userId);

        // Assert
        assertThat(result).isEqualTo(transfer);
    }

    @Test
    @DisplayName("Should throw when transfer does not exist or belongs to another user")
    void findById_ShouldThrowWhenTransferDoesNotExist() {
        // Arrange
        given(transferRepository.findByIdAndUser_Id(
                transferId, userId
        )).willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() ->
                transferService.findById(transferId, userId)
        ).isInstanceOf(ResourceNotFoundException.class);
    }

    // ==============================
    // FIND ALL
    // ==============================

    @Test
    @DisplayName("Should return paged transfers")
    void findAll_ShouldReturnPagedTransfers() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        Page<Transfer> expectedPage =
                new PageImpl<>(List.of(transfer));

        given(transferRepository.findAllByUser_Id(userId, pageable))
                .willReturn(expectedPage);

        // Act
        Page<Transfer> result = transferService.findAll(userId, pageable);

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst()).isEqualTo(transfer);
    }

    // ==============================
    // FIND ALL BY STATUS
    // ==============================

    @Test
    @DisplayName("Should return paged transfers by status")
    void findAllByStatus_ShouldReturnPagedTransfers() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        Page<Transfer> expectedPage =
                new PageImpl<>(List.of(transfer));

        given(transferRepository.findAllByUser_IdAndStatus(
                userId, TransferStatus.PENDING, pageable
        )).willReturn(expectedPage);

        // Act
        Page<Transfer> result = transferService.findAllByStatus(
                userId,
                TransferStatus.PENDING,
                pageable
        );

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst()).isEqualTo(transfer);
    }

    @Test
    @DisplayName("Should throw when status is null")
    void findAllByStatus_ShouldThrowWhenStatusIsNull() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        // Act & Assert
        assertThatThrownBy(() ->
                transferService.findAllByStatus(userId, null, pageable)
        ).isInstanceOf(BusinessException.class);

        then(transferRepository).shouldHaveNoInteractions();
    }

    // ==============================
    // FIND ALL BY DATE RANGE
    // ==============================

    @Test
    @DisplayName("Should return transfers within date range")
    void findAllByDateRange_ShouldReturnPagedTransfers() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        LocalDate startDate = transferDate.minusDays(10);
        LocalDate endDate = transferDate.plusDays(10);

        Page<Transfer> expectedPage =
                new PageImpl<>(List.of(transfer));

        given(transferRepository.findAllByUser_IdAndTransferDateBetween(
                userId, startDate, endDate, pageable
        )).willReturn(expectedPage);

        // Act
        Page<Transfer> result = transferService.findAllByDateRange(
                userId,
                startDate,
                endDate,
                pageable
        );

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst()).isEqualTo(transfer);
    }

    @Test
    @DisplayName("Should throw when start date is null")
    void findAllByDateRange_ShouldThrowWhenStartDateIsNull() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        // Act & Assert
        assertThatThrownBy(() ->
                transferService.findAllByDateRange(
                        userId, null, transferDate, pageable
                )
        ).isInstanceOf(BusinessException.class);

        then(transferRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when end date is null")
    void findAllByDateRange_ShouldThrowWhenEndDateIsNull() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        // Act & Assert
        assertThatThrownBy(() ->
                transferService.findAllByDateRange(
                        userId, transferDate, null, pageable
                )
        ).isInstanceOf(BusinessException.class);

        then(transferRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when start date is after end date")
    void findAllByDateRange_ShouldThrowWhenStartDateIsAfterEndDate() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);

        // Act & Assert
        assertThatThrownBy(() ->
                transferService.findAllByDateRange(
                        userId,
                        transferDate.plusDays(10),
                        transferDate,
                        pageable
                )
        ).isInstanceOf(BusinessException.class);

        then(transferRepository).shouldHaveNoInteractions();
    }

    // ==============================
    // COMPLETE
    // ==============================

    @Test
    @DisplayName("Should complete pending transfer and validate source account balance")
    void complete_ShouldCompletePendingTransferAndValidateBalance() {
        // Arrange
        given(transferRepository.findByIdAndUser_Id(
                transferId, userId
        )).willReturn(Optional.of(transfer));

        // Act
        Transfer result = transferService.complete(transferId, userId);

        // Assert
        assertThat(result.getStatus()).isEqualTo(TransferStatus.COMPLETED);

        then(accountBalanceService).should()
                .validateAvailableBalance(
                        sourceAccountId,
                        userId,
                        amount
                );
    }

    @Test
    @DisplayName("Should throw when transfer does not exist")
    void complete_ShouldThrowWhenTransferDoesNotExist() {
        // Arrange
        given(transferRepository.findByIdAndUser_Id(
                transferId, userId
        )).willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() ->
                transferService.complete(transferId, userId)
        ).isInstanceOf(ResourceNotFoundException.class);

        then(accountBalanceService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when transfer is already completed")
    void complete_ShouldThrowWhenTransferIsAlreadyCompleted() {
        // Arrange
        transfer.complete();

        given(transferRepository.findByIdAndUser_Id(
                transferId, userId
        )).willReturn(Optional.of(transfer));

        // Act & Assert
        assertThatThrownBy(() ->
                transferService.complete(transferId, userId)
        ).isInstanceOf(BusinessException.class);

        then(accountBalanceService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when transfer is cancelled")
    void complete_ShouldThrowWhenTransferIsCancelled() {
        // Arrange
        transfer.cancel("Incorrect transfer");

        given(transferRepository.findByIdAndUser_Id(
                transferId, userId
        )).willReturn(Optional.of(transfer));

        // Act & Assert
        assertThatThrownBy(() ->
                transferService.complete(transferId, userId)
        ).isInstanceOf(BusinessException.class);

        then(accountBalanceService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should propagate insufficient balance exception")
    void complete_ShouldThrowWhenBalanceIsInsufficient() {
        // Arrange
        given(transferRepository.findByIdAndUser_Id(
                transferId, userId
        )).willReturn(Optional.of(transfer));

        willThrow(new BusinessException("Insufficient balance."))
                .given(accountBalanceService)
                .validateAvailableBalance(sourceAccountId, userId, amount);

        // Act & Assert
        assertThatThrownBy(() ->
                transferService.complete(transferId, userId)
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Insufficient balance.");

        assertThat(transfer.getStatus()).isEqualTo(TransferStatus.PENDING);
    }

    // ==============================
    // CANCEL
    // ==============================

    @Test
    @DisplayName("Should cancel pending transfer")
    void cancel_ShouldCancelPendingTransfer() {
        // Arrange
        given(transferRepository.findByIdAndUser_Id(
                transferId, userId
        )).willReturn(Optional.of(transfer));

        // Act
        Transfer result = transferService.cancel(
                transferId,
                userId,
                "Incorrect transfer"
        );

        // Assert
        assertThat(result.getStatus()).isEqualTo(TransferStatus.CANCELLED);
        assertThat(result.getCancellationReason()).isEqualTo("Incorrect transfer");
        assertThat(result.getCancelledAt()).isNotNull();

        then(accountBalanceService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when cancelling completed transfer")
    void cancel_ShouldThrowWhenTransferIsAlreadyCompleted() {
        // Arrange
        transfer.complete();

        given(transferRepository.findByIdAndUser_Id(
                transferId, userId
        )).willReturn(Optional.of(transfer));

        // Act & Assert
        assertThatThrownBy(() ->
                transferService.cancel(
                        transferId,
                        userId,
                        "Incorrect transfer"
                )
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Only pending transfers can be cancelled.");

        then(accountBalanceService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw when transfer is already cancelled")
    void cancel_ShouldThrowWhenTransferIsAlreadyCancelled() {
        // Arrange
        transfer.cancel("First cancellation");

        given(transferRepository.findByIdAndUser_Id(
                transferId, userId
        )).willReturn(Optional.of(transfer));

        // Act & Assert
        assertThatThrownBy(() ->
                transferService.cancel(
                        transferId,
                        userId,
                        "Second cancellation"
                )
        ).isInstanceOf(BusinessException.class);

        then(accountBalanceService).shouldHaveNoInteractions();
    }

    // ==============================
    // HELPERS
    // ==============================

    private void mockValidTransferDependencies() {
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        given(accountRepository.findByIdAndUser_IdAndActiveTrue(
                sourceAccountId, userId
        )).willReturn(Optional.of(sourceAccount));

        given(accountRepository.findByIdAndUser_IdAndActiveTrue(
                destinationAccountId, userId
        )).willReturn(Optional.of(destinationAccount));
    }

    private void assertInvalidAmount(BigDecimal invalidAmount) {
        // Arrange
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // Act & Assert
        assertThatThrownBy(() -> transferService.create(
                userId,
                sourceAccountId,
                destinationAccountId,
                invalidAmount,
                transferDate,
                "Monthly savings"
        )).isInstanceOf(BusinessException.class);

        then(accountRepository).shouldHaveNoInteractions();
        then(transferRepository).shouldHaveNoInteractions();
        then(accountBalanceService).shouldHaveNoInteractions();
    }
}