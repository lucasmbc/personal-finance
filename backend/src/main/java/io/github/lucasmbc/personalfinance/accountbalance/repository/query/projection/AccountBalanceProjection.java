package io.github.lucasmbc.personalfinance.accountbalance.repository.query.projection;

import io.github.lucasmbc.personalfinance.account.entity.AccountType;

import java.math.BigDecimal;
import java.util.UUID;

public record AccountBalanceProjection(
        UUID accountId,
        UUID userId,
        String accountName,
        AccountType accountType,
        String currency,
        BigDecimal initialBalance,
        BigDecimal currentBalance
) {
}
