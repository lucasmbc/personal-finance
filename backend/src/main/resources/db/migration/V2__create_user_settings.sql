CREATE TABLE user_settings (
    user_id UUID PRIMARY KEY,

    currency VARCHAR(3) NOT NULL DEFAULT 'BRL',

    language VARCHAR(10) NOT NULL DEFAULT 'pt-BR',

    theme VARCHAR(20) NOT NULL DEFAULT 'SYSTEM',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_user_settings_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_user_settings_currency
        CHECK (currency = 'BRL'),

    CONSTRAINT chk_user_settings_theme
        CHECK (theme IN ('LIGHT', 'DARK', 'SYSTEM'))
);
