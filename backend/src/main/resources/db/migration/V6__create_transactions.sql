CREATE TABLE transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    user_id UUID NOT NULL,

    account_id UUID NOT NULL,

    category_id UUID NOT NULL,

    description VARCHAR(255) NOT NULL,

    amount NUMERIC(15,2) NOT NULL,

    type VARCHAR(20) NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    transaction_date DATE NOT NULL,

    due_date DATE,

    payment_date DATE,

    notes TEXT,

    cancelled_at TIMESTAMPTZ,

    cancellation_reason VARCHAR(255),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_transactions_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_transactions_account
        FOREIGN KEY (user_id, account_id)
        REFERENCES accounts(user_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_transactions_category
        FOREIGN KEY (user_id, category_id, type)
        REFERENCES categories(user_id, id, type)
        ON DELETE RESTRICT,

    CONSTRAINT chk_transactions_amount
        CHECK (amount > 0),

    CONSTRAINT chk_transactions_type
        CHECK (type IN ('INCOME', 'EXPENSE')),

    CONSTRAINT chk_transactions_status
        CHECK (status IN (
            'PENDING',
            'COMPLETED',
            'CANCELLED'
        )),

    CONSTRAINT chk_transactions_description
        CHECK (length(trim(description)) > 0),

    CONSTRAINT chk_transactions_payment_date
        CHECK (
            (status = 'COMPLETED' AND payment_date IS NOT NULL)
            OR
            (status IN ('PENDING', 'CANCELLED') AND payment_date IS NULL)
        ),

    CONSTRAINT chk_transactions_cancellation
        CHECK (
            (status = 'CANCELLED' AND cancelled_at IS NOT NULL)
            OR
            (status <> 'CANCELLED' AND cancelled_at IS NULL)
        ),

    CONSTRAINT chk_transactions_due_date
        CHECK (
            due_date IS NULL
            OR due_date >= transaction_date
        )
);

CREATE INDEX idx_transactions_user_date
    ON transactions(user_id, transaction_date DESC);

CREATE INDEX idx_transactions_account
    ON transactions(account_id);

CREATE INDEX idx_transactions_category
    ON transactions(category_id);

CREATE INDEX idx_transactions_user_status
    ON transactions(user_id, status);

CREATE INDEX idx_transactions_user_type_date
    ON transactions(user_id, type, transaction_date DESC);

CREATE INDEX idx_transactions_user_payment_date
    ON transactions(user_id, payment_date DESC)
    WHERE status = 'COMPLETED';
