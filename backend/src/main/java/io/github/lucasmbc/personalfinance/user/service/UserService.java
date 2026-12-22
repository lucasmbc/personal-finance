package io.github.lucasmbc.personalfinance.user.service;

import io.github.lucasmbc.personalfinance.category.entity.Category;
import io.github.lucasmbc.personalfinance.category.entity.CategoryType;
import io.github.lucasmbc.personalfinance.category.repository.CategoryRepository;
import io.github.lucasmbc.personalfinance.common.exception.BusinessException;
import io.github.lucasmbc.personalfinance.common.exception.DuplicateResourceException;
import io.github.lucasmbc.personalfinance.user.entity.User;
import io.github.lucasmbc.personalfinance.user.repository.UserRepository;
import io.github.lucasmbc.personalfinance.usersettings.entity.Theme;
import io.github.lucasmbc.personalfinance.usersettings.entity.UserSettings;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public User register(String name, String email, String password) {

        validateRegistration(name, email, password);

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException(
                    "Email is already registered."
            );
        }

        User user = new User(
                name.trim(),
                normalizedEmail,
                passwordEncoder.encode(password)
        );

        UserSettings settings = new UserSettings(
                "BRL",
                "pt-BR",
                Theme.SYSTEM
        );

        user.setSettings(settings);

        User savedUser = userRepository.save(user);

        createDefaultCategories(savedUser);

        return savedUser;
    }

    private void createDefaultCategories(User user) {

        List<Category> categories = List.of(

                // Expense categories
                new Category(
                        user, "Alimentação",
                        CategoryType.EXPENSE,
                        null, null, null
                ),
                new Category(
                        user, "Moradia",
                        CategoryType.EXPENSE,
                        null, null, null
                ),
                new Category(
                        user, "Transporte",
                        CategoryType.EXPENSE,
                        null, null, null
                ),
                new Category(
                        user, "Saúde",
                        CategoryType.EXPENSE,
                        null, null, null
                ),

                // Income categories
                new Category(
                        user, "Salário",
                        CategoryType.INCOME,
                        null, null, null
                ),
                new Category(
                        user, "Freelance",
                        CategoryType.INCOME,
                        null, null, null
                ),
                new Category(
                        user, "Investimentos",
                        CategoryType.INCOME,
                        null, null, null
                )
        );

        categoryRepository.saveAll(categories);
    }

    private void validateRegistration(
            String name,
            String email,
            String password
    ) {
        if (name == null || name.isBlank()) {
            throw new BusinessException("Name is required.");
        }

        if (email == null || email.isBlank()) {
            throw new BusinessException("Email is required.");
        }

        if (password == null || password.isBlank()) {
            throw new BusinessException("Password is required.");
        }
    }
}
