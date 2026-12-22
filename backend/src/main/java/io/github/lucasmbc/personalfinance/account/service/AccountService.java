package io.github.lucasmbc.personalfinance.account.service;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import io.github.lucasmbc.personalfinance.account.entity.AccountType;
import io.github.lucasmbc.personalfinance.account.repository.AccountRepository;
import io.github.lucasmbc.personalfinance.accountbalance.repository.query.AccountBalanceQueryRepository;
import io.github.lucasmbc.personalfinance.accountbalance.repository.query.projection.AccountBalanceProjection;
import io.github.lucasmbc.personalfinance.common.exception.BusinessException;
import io.github.lucasmbc.personalfinance.common.exception.DuplicateResourceException;
import io.github.lucasmbc.personalfinance.common.exception.ResourceNotFoundException;
import io.github.lucasmbc.personalfinance.user.entity.User;
import io.github.lucasmbc.personalfinance.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final AccountBalanceQueryRepository balanceRepository;

    @Transactional
    public Account create(
            UUID userId,
            String name,
            AccountType type,
            BigDecimal initialBalance,
            String description
    ) {

        User user = findActiveUser(userId);

        validateAccount(name, type, initialBalance);

        String normalizedName = name.trim();

        if (accountRepository.existsByNameIgnoreCaseAndUser_Id(
                normalizedName, userId
        )) {
            throw new DuplicateResourceException(
                    "An account with this name already exists."
            );
        }

        Account account = new Account(
                user,
                normalizedName,
                type,
                initialBalance,
                description
        );

        return accountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public Account findById(UUID accountId, UUID userId) {

        return accountRepository
                .findByIdAndUser_Id(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found."
                ));
    }

    @Transactional(readOnly = true)
    public Page<Account> findAll(
            UUID userId,
            Pageable pageable
    ) {
        return accountRepository.findAllByUser_Id(
                userId, pageable
        );
    }

    @Transactional(readOnly = true)
    public Page<Account> findAllActive(
            UUID userId,
            Pageable pageable
    ) {
        return accountRepository.findAllByUser_IdAndActiveTrue(
                userId, pageable
        );
    }

    @Transactional
    public Account update(
            UUID accountId,
            UUID userId,
            String name,
            AccountType type,
            String description
    ) {

        Account account = findActiveAccount(accountId, userId);

        validateAccount(name, type, null);

        String normalizedName = name.trim();

        if (accountRepository.existsByNameIgnoreCaseAndUser_IdAndIdNot(
                normalizedName, userId, accountId
        )) {
            throw new DuplicateResourceException(
                    "An account with this name already exists."
            );
        }

        account.update(normalizedName, type, description);

        return account;
    }

    @Transactional
    public void deactivate(UUID accountId, UUID userId) {

        Account account = findActiveAccount(accountId, userId);

        account.deactivate();
    }

    @Transactional
    public void activate(UUID accountId, UUID userId) {

        findActiveUser(userId);

        Account account = accountRepository
                .findByIdAndUser_Id(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account not found."
                ));

        account.activate();
    }

    @Transactional(readOnly = true)
    public List<AccountBalanceProjection> findBalances(UUID userId) {

        return balanceRepository.findAllByUserId(userId);
    }

    @Transactional(readOnly = true)
    public AccountBalanceProjection findBalanceByAccountId(
            UUID accountId,
            UUID userId
    ) {

        return balanceRepository
                .findByAccountId(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account balance not found."
                ));
    }

    private User findActiveUser(UUID userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found."
                ));

        if (!user.isActive()) {
            throw new BusinessException(
                    "Inactive users cannot manage accounts."
            );
        }

        return user;
    }

    private Account findActiveAccount(
            UUID accountId,
            UUID userId
    ) {

        return accountRepository
                .findByIdAndUser_IdAndActiveTrue(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Active account not found."
                ));
    }

    private void validateAccount(
            String name,
            AccountType type,
            BigDecimal initialBalance
    ) {

        if (name == null || name.isBlank()) {
            throw new BusinessException("Account name is required.");
        }

        if (type == null) {
            throw new BusinessException("Account type is required.");
        }

        if (initialBalance != null && initialBalance.signum() < 0) {
            throw new BusinessException(
                    "Initial balance cannot be negative."
            );
        }
    }
}
