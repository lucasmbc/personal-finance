package io.github.lucasmbc.personalfinance.account.repository;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<Account, UUID> {

    Page<Account> findAllByUser_Id(
            UUID userId,
            Pageable pageable
    );

    Page<Account> findAllByUser_IdAndActiveTrue(
            UUID userId,
            Pageable pageable
    );

    Optional<Account> findByIdAndUser_Id(
            UUID accountId,
            UUID userId
    );

    Optional<Account> findByIdAndUser_IdAndActiveTrue(
            UUID accountId,
            UUID userId
    );

    boolean existsByNameIgnoreCaseAndUser_Id(
            String name,
            UUID userId
    );
}
