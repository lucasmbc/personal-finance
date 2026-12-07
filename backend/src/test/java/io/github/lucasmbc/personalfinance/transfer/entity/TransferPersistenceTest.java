package io.github.lucasmbc.personalfinance.transfer.entity;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import io.github.lucasmbc.personalfinance.account.entity.AccountType;
import io.github.lucasmbc.personalfinance.config.AbstractIntegrationTest;
import io.github.lucasmbc.personalfinance.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TransferPersistenceTest extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistTransferBetweenAccounts() {
        // Arrange
        User user = new User(
                "Lucas",
                "lucas@example.com",
                "hashed_password"
        );

        entityManager.persist(user);

        Account source = new Account(
                user,
                "Conta Corrente",
                AccountType.CHECKING,
                new BigDecimal("2000.00"),
                null
        );

        Account destination = new Account(
                user,
                "Poupança",
                AccountType.SAVINGS,
                new BigDecimal("500.00"),
                null
        );

        entityManager.persist(source);
        entityManager.persist(destination);

        Transfer transfer = new Transfer(
                user,
                source,
                destination,
                new BigDecimal("300.00"),
                LocalDate.of(2026, 12, 5),
                "Reserva mensal"
        );

        // Act
        entityManager.persist(transfer);
        entityManager.flush();
        entityManager.clear();

        Transfer savedTransfer =
                entityManager.find(Transfer.class, transfer.getId());

        // Assert
        assertThat(savedTransfer).isNotNull();
        assertThat(savedTransfer.getUser().getId()).isEqualTo(user.getId());
        assertThat(savedTransfer.getSourceAccount().getId())
                .isEqualTo(source.getId());
        assertThat(savedTransfer.getDestinationAccount().getId())
                .isEqualTo(destination.getId());
        assertThat(savedTransfer.getAmount())
                .isEqualByComparingTo("300.00");
        assertThat(savedTransfer.getStatus())
                .isEqualTo(TransferStatus.COMPLETED);
        assertThat(savedTransfer.getCreatedAt()).isNotNull();
    }

}