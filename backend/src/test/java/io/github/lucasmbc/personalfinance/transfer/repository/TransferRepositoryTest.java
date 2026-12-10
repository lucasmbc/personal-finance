package io.github.lucasmbc.personalfinance.transfer.repository;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import io.github.lucasmbc.personalfinance.config.AbstractIntegrationTest;
import io.github.lucasmbc.personalfinance.support.TestDataFactory;
import io.github.lucasmbc.personalfinance.transfer.entity.Transfer;
import io.github.lucasmbc.personalfinance.transfer.entity.TransferStatus;
import io.github.lucasmbc.personalfinance.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TransferRepositoryTest extends AbstractIntegrationTest {

    @Autowired
    private TransferRepository transferRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldFindTransfersByUserAndDateRange() {
        // Arrange
        User user = TestDataFactory.createUser(
                entityManager,
                "lucas@example.com"
        );

        Account source = TestDataFactory.createAccount(
                entityManager,
                user,
                "Conta corrente",
                new BigDecimal("2000.00")
        );

        Account destination = TestDataFactory.createAccount(
                entityManager,
                user,
                "Poupança",
                new BigDecimal("500.00")
        );

        Transfer transfer1 = new Transfer(
                user,
                source,
                destination,
                new BigDecimal("200.00"),
                LocalDate.of(2026, 12, 5),
                "Transferência 1"
        );

        Transfer transfer2 = new Transfer(
                user,
                source,
                destination,
                new BigDecimal("300.00"),
                LocalDate.of(2026, 12, 10),
                "Transferência 2"
        );

        Transfer transferOutsidePeriod = new Transfer(
                user,
                source,
                destination,
                new BigDecimal("100.00"),
                LocalDate.of(2026, 11, 20),
                "Transferência anterior"
        );

        entityManager.persist(transfer1);
        entityManager.persist(transfer2);
        entityManager.persist(transferOutsidePeriod);
        entityManager.flush();

        // Act
        Page<Transfer> result =
                transferRepository.findAllByUser_IdAndTransferDateBetween(
                        user.getId(),
                        LocalDate.of(2026, 12, 1),
                        LocalDate.of(2026, 12, 31),
                        PageRequest.of(
                                0,
                                10,
                                Sort.by(
                                        Sort.Order.desc("transferDate"),
                                        Sort.Order.desc("id")
                                )
                        )
                );

        // Assert
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent())
                .extracting(Transfer::getDescription)
                .containsExactly("Transferência 2", "Transferência 1");
    }

    @Test
    void shouldFindTransfersByStatusAndUserId() {
        // Arrange
        User user = TestDataFactory.createUser(
                entityManager,
                "lucas@example.com"
        );

        Account source = TestDataFactory.createAccount(
                entityManager,
                user,
                "Conta corrente",
                BigDecimal.ZERO
        );

        Account destination = TestDataFactory.createAccount(
                entityManager,
                user,
                "Poupança",
                BigDecimal.ZERO
        );

        Transfer completed = new Transfer(
                user,
                source,
                destination,
                new BigDecimal("200.00"),
                LocalDate.now(),
                "Concluída"
        );

        Transfer pending = new Transfer(
                user,
                source,
                destination,
                new BigDecimal("300.00"),
                LocalDate.now(),
                "Pendente",
                TransferStatus.PENDING
        );

        entityManager.persist(completed);
        entityManager.persist(pending);
        entityManager.flush();

        // Act
        Page<Transfer> result =
                transferRepository.findAllByUser_IdAndStatus(
                        user.getId(),
                        TransferStatus.COMPLETED,
                        PageRequest.of(0, 10)
                );

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().getStatus())
                .isEqualTo(TransferStatus.COMPLETED);
    }

    @Test
    void shouldNotFindTransferFromAnotherUser() {
        // Arrange
        User user1 = TestDataFactory.createUser(
                entityManager,
                "user1@example.com"
        );

        User user2 = TestDataFactory.createUser(
                entityManager,
                "user2@example.com"
        );

        Account source1 = TestDataFactory.createAccount(
                entityManager, user1, "Conta 1", BigDecimal.ZERO
        );

        Account destination1 = TestDataFactory.createAccount(
                entityManager, user1, "Poupança 1", BigDecimal.ZERO
        );

        Account source2 = TestDataFactory.createAccount(
                entityManager, user2, "Conta 2", BigDecimal.ZERO
        );

        Account destination2 = TestDataFactory.createAccount(
                entityManager, user2, "Poupança 2", BigDecimal.ZERO
        );

        entityManager.persist(new Transfer(
                user1,
                source1,
                destination1,
                new BigDecimal("100.00"),
                LocalDate.now(),
                "Transferência usuário 1"
        ));

        entityManager.persist(new Transfer(
                user2,
                source2,
                destination2,
                new BigDecimal("200.00"),
                LocalDate.now(),
                "Transferência usuário 2"
        ));

        entityManager.flush();

        // Act
        Page<Transfer> result = transferRepository.findAllByUser_Id(
                user1.getId(),
                PageRequest.of(0, 10)
        );

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().getDescription())
                .isEqualTo("Transferência usuário 1");
    }

    @Test
    void shouldFindPendingTransfersByUserId() {
        // Arrange
        User user = TestDataFactory.createUser(
                entityManager,
                "lucas@example.com"
        );

        Account source = TestDataFactory.createAccount(
                entityManager, user, "Conta corrente", BigDecimal.ZERO
        );

        Account destination = TestDataFactory.createAccount(
                entityManager, user, "Poupança", BigDecimal.ZERO
        );

        Transfer pending = new Transfer(
                user,
                source,
                destination,
                new BigDecimal("300.00"),
                LocalDate.now(),
                "Transferência pendente",
                TransferStatus.PENDING
        );

        entityManager.persist(pending);
        entityManager.flush();

        // Act
        Page<Transfer> result =
                transferRepository.findAllByUser_IdAndStatus(
                        user.getId(),
                        TransferStatus.PENDING,
                        PageRequest.of(0, 10)
                );

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().getStatus())
                .isEqualTo(TransferStatus.PENDING);
    }
}