package io.github.lucasmbc.personalfinance.account.repository;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
                SELECT a
                FROM Account a
                WHERE a.id = :accountId
                  AND a.user.id = :userId
                  AND a.active = true
            """)
    Optional<Account> findByIdAndUser_IdAndActiveTrueForUpdate(
            @Param("accountId") UUID accountId,
            @Param("userId") UUID userId
    );

    boolean existsByNameIgnoreCaseAndUser_Id(
            String name,
            UUID userId
    );

    boolean existsByNameIgnoreCaseAndUser_IdAndIdNot(
            String name,
            UUID userId,
            UUID accountId
    );

}
