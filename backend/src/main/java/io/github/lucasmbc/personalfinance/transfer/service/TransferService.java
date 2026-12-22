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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransferService {

    private final TransferRepository transferRepository;
    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final AccountBalanceService accountBalanceService;

    @Transactional
    public Transfer create(
            UUID userId,
            UUID sourceAccountId,
            UUID destinationAccountId,
            BigDecimal amount,
            LocalDate transferDate,
            String description
    ) {
        return create(
                userId,
                sourceAccountId,
                destinationAccountId,
                amount,
                transferDate,
                description,
                TransferStatus.COMPLETED
        );
    }

    @Transactional
    public Transfer create(
            UUID userId,
            UUID sourceAccountId,
            UUID destinationAccountId,
            BigDecimal amount,
            LocalDate transferDate,
            String description,
            TransferStatus status
    ) {
        User user = findActiveUser(userId);

        validateTransfer(
                sourceAccountId,
                destinationAccountId,
                amount,
                transferDate,
                status
        );

        Account sourceAccount = findActiveAccount(sourceAccountId, userId);
        Account destinationAccount = findActiveAccount(destinationAccountId, userId);

        if (status == TransferStatus.COMPLETED) {
            accountBalanceService.validateAvailableBalance(
                    sourceAccountId,
                    userId,
                    amount
            );
        }

        Transfer transfer = new Transfer(
                user,
                sourceAccount,
                destinationAccount,
                amount,
                transferDate,
                description,
                status
        );

        return transferRepository.save(transfer);
    }

    @Transactional(readOnly = true)
    public Transfer findById(UUID transferId, UUID userId) {
        return transferRepository.findByIdAndUser_Id(transferId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Transfer not found."));
    }

    @Transactional(readOnly = true)
    public Page<Transfer> findAll(UUID userId, Pageable pageable) {
        return transferRepository.findAllByUser_Id(userId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Transfer> findAllByStatus(
            UUID userId,
            TransferStatus status,
            Pageable pageable
    ) {
        if (status == null) {
            throw new BusinessException("Transfer status is required.");
        }

        return transferRepository.findAllByUser_IdAndStatus(
                userId,
                status,
                pageable
        );
    }

    @Transactional(readOnly = true)
    public Page<Transfer> findAllByDateRange(
            UUID userId,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable
    ) {
        validateDateRange(startDate, endDate);

        return transferRepository.findAllByUser_IdAndTransferDateBetween(
                userId,
                startDate,
                endDate,
                pageable
        );
    }

    @Transactional
    public Transfer complete(UUID transferId, UUID userId) {
        Transfer transfer = findById(transferId, userId);

        if (transfer.getStatus() != TransferStatus.PENDING) {
            throw new BusinessException(
                    "Only pending transfers can be completed."
            );
        }

        accountBalanceService.validateAvailableBalance(
                transfer.getSourceAccount().getId(),
                userId,
                transfer.getAmount()
        );

        transfer.complete();

        return transfer;
    }

    @Transactional
    public Transfer cancel(
            UUID transferId,
            UUID userId,
            String reason
    ) {
        Transfer transfer = findById(transferId, userId);

        if (transfer.getStatus() != TransferStatus.PENDING) {
            throw new BusinessException(
                    "Only pending transfers can be cancelled."
            );
        }

        transfer.cancel(reason);

        return transfer;
    }

    private User findActiveUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found."));

        if (!user.isActive()) {
            throw new BusinessException("User is inactive.");
        }

        return user;
    }

    private Account findActiveAccount(UUID accountId, UUID userId) {
        return accountRepository
                .findByIdAndUser_IdAndActiveTrue(accountId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Active account not found."
                        ));
    }

    private void validateTransfer(
            UUID sourceAccountId,
            UUID destinationAccountId,
            BigDecimal amount,
            LocalDate transferDate,
            TransferStatus status
    ) {
        if (sourceAccountId == null || destinationAccountId == null) {
            throw new BusinessException("Source and destination accounts are required.");
        }

        if (sourceAccountId.equals(destinationAccountId)) {
            throw new BusinessException(
                    "Source and destination accounts must be different."
            );
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(
                    "Transfer amount must be greater than zero."
            );
        }

        if (transferDate == null) {
            throw new BusinessException("Transfer date is required.");
        }

        if (status == null) {
            throw new BusinessException("Transfer status is required.");
        }

        if (status == TransferStatus.CANCELLED) {
            throw new BusinessException(
                    "A transfer cannot be created with cancelled status."
            );
        }
    }

    private void validateDateRange(
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (startDate == null || endDate == null) {
            throw new BusinessException(
                    "Start date and end date are required."
            );
        }

        if (startDate.isAfter(endDate)) {
            throw new BusinessException(
                    "Start date cannot be after end date."
            );
        }
    }
}
