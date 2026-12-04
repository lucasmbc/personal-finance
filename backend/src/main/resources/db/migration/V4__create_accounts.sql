CREATE TABLE accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    user_id UUID NOT NULL,

    name VARCHAR(100) NOT NULL,

    type VARCHAR(30) NOT NULL,

    initial_balance NUMERIC(15,2) NOT NULL DEFAULT 0,

    currency VARCHAR(3) NOT NULL DEFAULT 'BRL',

    description VARCHAR(255),

    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_accounts_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT uq_accounts_user_id
        UNIQUE (user_id, id),

    CONSTRAINT chk_accounts_name
        CHECK (length(trim(name)) > 0),

    CONSTRAINT chk_accounts_type
        CHECK (type IN (
            'CHECKING',
            'SAVINGS',
            'CASH',
            'INVESTMENT'
        )),

    CONSTRAINT chk_accounts_initial_balance
        CHECK (initial_balance >= 0),

    CONSTRAINT chk_accounts_currency
        CHECK (currency = 'BRL')
);

CREATE INDEX idx_accounts_user
    ON accounts(user_id);

CREATE INDEX idx_accounts_user_active
    ON accounts(user_id, is_active);
