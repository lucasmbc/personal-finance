package io.github.lucasmbc.personalfinance.account.entity;

import io.github.lucasmbc.personalfinance.common.util.BaseEntity;
import io.github.lucasmbc.personalfinance.user.entity.User;
import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Entity
@Table(
        name = "accounts",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_accounts_user_id_id",
                        columnNames = {"user_id", "id"}
                )
        }
)
public class Account extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountType type;

    @Column(name = "initial_balance", nullable = false, precision = 15, scale = 2)
    private BigDecimal initialBalance = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    private String currency = "BRL";

    @Column(length = 255)
    private String description;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    protected Account() {
    }

    public Account(
            User user,
            String name,
            AccountType type,
            BigDecimal initialBalance,
            String description
    ) {
        this.user = user;
        this.name = name;
        this.type = type;
        this.initialBalance = initialBalance;
        this.description = description;
    }

    public void update(String name, AccountType type, String description) {
        this.name = name;
        this.type = type;
        this.description = description;
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

}
