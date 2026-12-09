package io.github.lucasmbc.personalfinance.transaction.repository;

import io.github.lucasmbc.personalfinance.transaction.entity.Transaction;
import io.github.lucasmbc.personalfinance.transaction.entity.TransactionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository
        extends JpaRepository<Transaction, UUID>,
        JpaSpecificationExecutor<Transaction> {

    Optional<Transaction> findByIdAndUser_Id(
            UUID transactionId,
            UUID userId
    );

    Page<Transaction> findAllByUser_Id(
            UUID userId,
            Pageable pageable
    );

    Page<Transaction> findAllByUser_IdAndStatus(
            UUID userId,
            TransactionStatus status,
            Pageable pageable
    );

    boolean existsByIdAndUser_Id(
            UUID transactionId,
            UUID userId
    );
}
