package io.github.lucasmbc.personalfinance.transaction.repository;

import io.github.lucasmbc.personalfinance.category.entity.CategoryType;
import io.github.lucasmbc.personalfinance.transaction.entity.TransactionStatus;

import java.time.LocalDate;
import java.util.UUID;

public record TransactionFilter(
        UUID accountId,
        UUID categoryId,
        CategoryType type,
        TransactionStatus status,
        LocalDate startDate,
        LocalDate endDate,
        String description
) {
}
