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
import io.github.lucasmbc.personalfinance.transaction.repository.specification.TransactionSpecifications;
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
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final AccountBalanceService accountBalanceService;

    @Transactional
    public Transaction create(
            UUID userId,
            UUID accountId,
            UUID categoryId,
            String description,
            BigDecimal amount,
            CategoryType type,
            LocalDate transactionDate,
            LocalDate dueDate,
            String notes
    ) {
        User user = findActiveUser(userId);

        validateTransaction(description, amount, type, transactionDate, dueDate);

        Account account = findActiveAccount(accountId, userId);
        Category category = findActiveCategory(categoryId, userId);

        validateCategoryType(category, type);

        Transaction transaction = new Transaction(
                user,
                account,
                category,
                description.trim(),
                amount,
                type,
                transactionDate,
                dueDate,
                notes
        );

        return transactionRepository.save(transaction);
    }

    @Transactional(readOnly = true)
    public Transaction findById(UUID transactionId, UUID userId) {
        return transactionRepository.findByIdAndUser_Id(transactionId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Transaction not found."));
    }

    @Transactional(readOnly = true)
    public Page<Transaction> findAll(UUID userId, Pageable pageable) {
        return transactionRepository.findAllByUser_Id(userId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Transaction> findAllByStatus(
            UUID userId,
            TransactionStatus status,
            Pageable pageable
    ) {
        if (status == null) {
            throw new BusinessException("Transaction status is required.");
        }

        return transactionRepository.findAllByUser_IdAndStatus(
                userId,
                status,
                pageable
        );
    }

    @Transactional(readOnly = true)
    public Page<Transaction> findAllWithFilters(
            UUID userId,
            TransactionFilter filter,
            Pageable pageable
    ) {
        validateFilter(filter);

        return transactionRepository.findAll(
                TransactionSpecifications.withFilters(userId, filter),
                pageable
        );
    }

    @Transactional
    public Transaction complete(
            UUID transactionId,
            UUID userId,
            LocalDate paymentDate
    ) {
        Transaction transaction = findById(transactionId, userId);

        if (paymentDate == null) {
            throw new BusinessException("Payment date is required.");
        }

        if (transaction.getStatus() != TransactionStatus.PENDING) {
            throw new BusinessException(
                    "Only pending transactions can be completed."
            );
        }

        if (transaction.getType() == CategoryType.EXPENSE) {
            accountBalanceService.validateAvailableBalance(
                    transaction.getAccount().getId(),
                    userId,
                    transaction.getAmount()
            );
        }

        transaction.complete(paymentDate);

        return transaction;
    }

    @Transactional
    public Transaction cancel(
            UUID transactionId,
            UUID userId,
            String reason
    ) {
        Transaction transaction = findById(transactionId, userId);

        if (transaction.getStatus() != TransactionStatus.PENDING) {
            throw new BusinessException(
                    "Only pending transactions can be cancelled."
            );
        }

        transaction.cancel(reason);

        return transaction;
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

    private Category findActiveCategory(UUID categoryId, UUID userId) {
        return categoryRepository
                .findByIdAndUser_IdAndActiveTrue(categoryId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Active category not found."
                        ));
    }

    private void validateTransaction(
            String description,
            BigDecimal amount,
            CategoryType type,
            LocalDate transactionDate,
            LocalDate dueDate
    ) {
        if (description == null || description.isBlank()) {
            throw new BusinessException("Transaction description is required.");
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(
                    "Transaction amount must be greater than zero."
            );
        }

        if (type == null) {
            throw new BusinessException("Transaction type is required.");
        }

        if (transactionDate == null) {
            throw new BusinessException("Transaction date is required.");
        }

        if (dueDate != null && dueDate.isBefore(transactionDate)) {
            throw new BusinessException(
                    "Due date cannot be before transaction date."
            );
        }
    }

    private void validateCategoryType(Category category, CategoryType type) {
        if (category.getType() != type) {
            throw new BusinessException(
                    "Category type does not match transaction type."
            );
        }
    }

    private void validateFilter(TransactionFilter filter) {
        if (filter == null) {
            return;
        }

        if (filter.startDate() != null
                && filter.endDate() != null
                && filter.startDate().isAfter(filter.endDate())) {
            throw new BusinessException(
                    "Start date cannot be after end date."
            );
        }
    }
}
