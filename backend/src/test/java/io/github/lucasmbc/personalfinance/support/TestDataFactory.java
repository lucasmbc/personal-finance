package io.github.lucasmbc.personalfinance.support;

import io.github.lucasmbc.personalfinance.account.entity.Account;
import io.github.lucasmbc.personalfinance.account.entity.AccountType;
import io.github.lucasmbc.personalfinance.category.entity.Category;
import io.github.lucasmbc.personalfinance.category.entity.CategoryType;
import io.github.lucasmbc.personalfinance.user.entity.User;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;

public final class TestDataFactory {

    private TestDataFactory() {
    }

    public static User createUser(EntityManager em, String email) {
        User user = new User(
                "Test User",
                email,
                "hashed_password"
        );

        em.persist(user);
        return user;
    }

    public static Account createAccount(
            EntityManager em,
            User user,
            String name,
            BigDecimal initialBalance
    ) {
        Account account = new Account(
                user,
                name,
                AccountType.CHECKING,
                initialBalance,
                null
        );

        em.persist(account);
        return account;
    }

    public static Category createCategory(
            EntityManager em,
            User user,
            String name,
            CategoryType type
    ) {
        Category category = new Category(
                user,
                name,
                type,
                null,
                null,
                null
        );

        em.persist(category);
        return category;
    }
}
