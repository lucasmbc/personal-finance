package io.github.lucasmbc.personalfinance.accountbalance.repository.query;

import io.github.lucasmbc.personalfinance.account.entity.AccountType;
import io.github.lucasmbc.personalfinance.accountbalance.repository.query.projection.AccountBalanceProjection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class AccountBalanceQueryRepository {

    private final JdbcTemplate jdbcTemplate;

    public AccountBalanceQueryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<AccountBalanceProjection> findAllByUserId(UUID userId) {

        String sql = """
            SELECT
                account_id,
                user_id,
                account_name,
                account_type,
                currency,
                initial_balance,
                current_balance
            FROM account_balances
            WHERE user_id = ?
            ORDER BY account_name
            """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new AccountBalanceProjection(
                        rs.getObject("account_id", UUID.class),
                        rs.getObject("user_id", UUID.class),
                        rs.getString("account_name"),
                        AccountType.valueOf(rs.getString("account_type")),
                        rs.getString("currency"),
                        rs.getBigDecimal("initial_balance"),
                        rs.getBigDecimal("current_balance")
                ),
                userId
        );
    }

    public Optional<AccountBalanceProjection> findByAccountId(
            UUID accountId,
            UUID userId
    ) {
        String sql = """
            SELECT
                account_id,
                user_id,
                account_name,
                account_type,
                currency,
                initial_balance,
                current_balance
            FROM account_balances
            WHERE account_id = ?
              AND user_id = ?
            """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new AccountBalanceProjection(
                        rs.getObject("account_id", UUID.class),
                        rs.getObject("user_id", UUID.class),
                        rs.getString("account_name"),
                        AccountType.valueOf(rs.getString("account_type")),
                        rs.getString("currency"),
                        rs.getBigDecimal("initial_balance"),
                        rs.getBigDecimal("current_balance")
                ),
                accountId,
                userId
        ).stream().findFirst();
    }
}
