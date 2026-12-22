package io.github.lucasmbc.personalfinance.accountbalance.service;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import io.github.lucasmbc.personalfinance.account.repository.AccountRepository;
import io.github.lucasmbc.personalfinance.accountbalance.repository.query.AccountBalanceQueryRepository;
import io.github.lucasmbc.personalfinance.accountbalance.repository.query.projection.AccountBalanceProjection;
import io.github.lucasmbc.personalfinance.common.exception.BusinessException;
import io.github.lucasmbc.personalfinance.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountBalanceService {

    private final AccountRepository accountRepository;
    private final AccountBalanceQueryRepository accountBalanceQueryRepository;

    /**
     * Returns the balances of all accounts belonging to a user.
     */
    @Transactional(readOnly = true)
    public List<AccountBalanceProjection> findAllByUserId(UUID userId) {
        return accountBalanceQueryRepository.findAllByUserId(userId);
    }

    /**
     * Returns the balance of a specific account belonging to a user.
     */
    @Transactional(readOnly = true)
    public AccountBalanceProjection findByAccountId(
            UUID accountId,
            UUID userId
    ) {
        return accountBalanceQueryRepository
                .findByAccountId(accountId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Account balance not found."
                        ));
    }

    /**
     * Locks the account and validates whether it has enough available balance.
     *
     * The pessimistic lock remains active until the outer transaction finishes.
     */
    @Transactional
    public void validateAvailableBalance(
            UUID accountId,
            UUID userId,
            BigDecimal amount
    ) {
        validateAmount(amount);

        // Lock the account before reading its current balance.
        findActiveAccountForUpdate(accountId, userId);

        AccountBalanceProjection balance =
                findByAccountId(accountId, userId);

        if (balance.currentBalance().compareTo(amount) < 0) {
            throw new BusinessException(
                    "Insufficient balance. Available balance: "
                            + balance.currentBalance()
            );
        }
    }

    private Account findActiveAccountForUpdate(
            UUID accountId,
            UUID userId
    ) {
        return accountRepository
                .findByIdAndUser_IdAndActiveTrueForUpdate(accountId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Active account not found."
                        ));
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(
                    "Amount must be greater than zero."
            );
        }
    }

}
