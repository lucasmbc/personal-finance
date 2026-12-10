package io.github.lucasmbc.personalfinance.usersettings.repository;

import io.github.lucasmbc.personalfinance.usersettings.entity.UserSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface UserSettingsRepository extends JpaRepository<UserSettings, UUID> {
}
