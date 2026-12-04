CREATE VIEW account_balances AS

WITH all_movements AS (

    -- Completed income and expense transactions
    SELECT
        account_id,
        CASE
            WHEN type = 'INCOME' THEN amount
            WHEN type = 'EXPENSE' THEN -amount
        END AS amount
    FROM transactions
    WHERE status = 'COMPLETED'

    UNION ALL

    -- Completed transfers leaving an account
    SELECT
        source_account_id AS account_id,
        -amount AS amount
    FROM transfers
    WHERE status = 'COMPLETED'

    UNION ALL

    -- Completed transfers entering an account
    SELECT
        destination_account_id AS account_id,
        amount
    FROM transfers
    WHERE status = 'COMPLETED'
),

movement_totals AS (
    SELECT
        account_id,
        SUM(amount) AS total_movements
    FROM all_movements
    GROUP BY account_id
)

SELECT
    a.id AS account_id,
    a.user_id,
    a.name AS account_name,
    a.type AS account_type,
    a.currency,
    a.initial_balance,

    a.initial_balance + COALESCE(
        mt.total_movements,
        0
    ) AS current_balance

FROM accounts a

LEFT JOIN movement_totals mt
    ON mt.account_id = a.id;
