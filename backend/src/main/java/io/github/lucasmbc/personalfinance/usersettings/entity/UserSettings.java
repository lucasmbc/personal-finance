package io.github.lucasmbc.personalfinance.usersettings.entity;

import io.github.lucasmbc.personalfinance.common.util.BaseEntity;
import io.github.lucasmbc.personalfinance.user.entity.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Entity
@Table(name = "user_settings")
public class UserSettings extends BaseEntity {

    @Id
    private UUID userId;

    @Setter
    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Getter
    @Column(nullable = false, length = 3)
    private String currency = "BRL";

    @Column(nullable = false, length = 10)
    private String language = "pt-BR";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Theme theme = Theme.SYSTEM;

    protected UserSettings() {
    }

    public UserSettings(String currency, String language, Theme theme) {
        this.currency = currency;
        this.language = language;
        this.theme = theme;
    }

}
