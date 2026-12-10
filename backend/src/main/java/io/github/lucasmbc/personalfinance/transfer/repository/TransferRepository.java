package io.github.lucasmbc.personalfinance.transfer.repository;

import io.github.lucasmbc.personalfinance.transfer.entity.Transfer;
import io.github.lucasmbc.personalfinance.transfer.entity.TransferStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransferRepository extends JpaRepository<Transfer, UUID> {

    Optional<Transfer> findByIdAndUser_Id(
            UUID transferId,
            UUID userId
    );

    Page<Transfer> findAllByUser_Id(
            UUID userId,
            Pageable pageable
    );

    Page<Transfer> findAllByUser_IdAndStatus(
            UUID userId,
            TransferStatus status,
            Pageable pageable
    );

    Page<Transfer> findAllByUser_IdAndTransferDateBetween(
            UUID userId,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable
    );

    List<Transfer> findAllBySourceAccount_IdAndUser_Id(
            UUID accountId,
            UUID userId
    );

    List<Transfer> findAllByDestinationAccount_IdAndUser_Id(
            UUID accountId,
            UUID userId
    );
}
