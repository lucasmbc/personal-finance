package io.github.lucasmbc.personalfinance.transaction.repository.specification;

import io.github.lucasmbc.personalfinance.transaction.entity.Transaction;
import io.github.lucasmbc.personalfinance.transaction.repository.TransactionFilter;
import org.springframework.data.jpa.domain.Specification;

import java.util.UUID;

public final class TransactionSpecifications {

    private TransactionSpecifications() {
    }

    public static Specification<Transaction> withFilters(
            UUID userId,
            TransactionFilter filter
    ) {
        Specification<Transaction> specification =
                (root, query, criteriaBuilder) ->
                        criteriaBuilder.equal(
                                root.get("user").get("id"),
                                userId
                        );

        if (filter == null) {
            return specification;
        }

        if (filter.accountId() != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.equal(
                                    root.get("account").get("id"),
                                    filter.accountId()
                            )
            );
        }

        if (filter.categoryId() != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.equal(
                                    root.get("category").get("id"),
                                    filter.categoryId()
                            )
            );
        }

        if (filter.type() != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.equal(
                                    root.get("type"),
                                    filter.type()
                            )
            );
        }

        if (filter.status() != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.equal(
                                    root.get("status"),
                                    filter.status()
                            )
            );
        }

        if (filter.startDate() != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.greaterThanOrEqualTo(
                                    root.get("transactionDate"),
                                    filter.startDate()
                            )
            );
        }

        if (filter.endDate() != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.lessThanOrEqualTo(
                                    root.get("transactionDate"),
                                    filter.endDate()
                            )
            );
        }

        if (filter.description() != null
                && !filter.description().isBlank()) {

            specification = specification.and(
                    (root, query, cb) ->
                            cb.like(
                                    cb.lower(root.get("description")),
                                    "%" + filter.description().trim().toLowerCase() + "%"
                            )
            );
        }

        return specification;
    }
}
