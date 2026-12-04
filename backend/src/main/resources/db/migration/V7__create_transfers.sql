CREATE TABLE transfers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    user_id UUID NOT NULL,

    source_account_id UUID NOT NULL,

    destination_account_id UUID NOT NULL,

    amount NUMERIC(15,2) NOT NULL,

    transfer_date DATE NOT NULL,

    description VARCHAR(255),

    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',

    cancelled_at TIMESTAMPTZ,

    cancellation_reason VARCHAR(255),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_transfers_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_transfers_source_account
        FOREIGN KEY (user_id, source_account_id)
        REFERENCES accounts(user_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_transfers_destination_account
        FOREIGN KEY (user_id, destination_account_id)
        REFERENCES accounts(user_id, id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_transfers_amount
        CHECK (amount > 0),

    CONSTRAINT chk_transfers_different_accounts
        CHECK (source_account_id <> destination_account_id),

    CONSTRAINT chk_transfers_status
        CHECK (status IN (
            'PENDING',
            'COMPLETED',
            'CANCELLED'
        )),

    CONSTRAINT chk_transfers_cancellation
        CHECK (
            (status = 'CANCELLED' AND cancelled_at IS NOT NULL)
            OR
            (status <> 'CANCELLED' AND cancelled_at IS NULL)
        )
);

CREATE INDEX idx_transfers_user_date
    ON transfers(user_id, transfer_date DESC);

CREATE INDEX idx_transfers_source_account
    ON transfers(source_account_id);

CREATE INDEX idx_transfers_destination_account
    ON transfers(destination_account_id);
