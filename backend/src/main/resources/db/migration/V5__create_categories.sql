CREATE TABLE categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    user_id UUID NOT NULL,

    name VARCHAR(100) NOT NULL,

    type VARCHAR(20) NOT NULL,

    description VARCHAR(255),

    color VARCHAR(20),

    icon VARCHAR(50),

    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_categories_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT uq_categories_user_id
        UNIQUE (user_id, id),

    CONSTRAINT chk_categories_name
        CHECK (length(trim(name)) > 0),

    CONSTRAINT chk_categories_type
        CHECK (type IN ('INCOME', 'EXPENSE'))

    CONSTRAINT uq_categories_user_id_type
        UNIQUE (user_id, id, type)
);

CREATE UNIQUE INDEX uk_categories_user_name_type
    ON categories(user_id, lower(name), type);

CREATE INDEX idx_categories_user
    ON categories(user_id);

CREATE INDEX idx_categories_user_type
    ON categories(user_id, type);

CREATE INDEX idx_transactions_user_payment_date
    ON transactions(user_id, payment_date DESC)
    WHERE status = 'COMPLETED';
