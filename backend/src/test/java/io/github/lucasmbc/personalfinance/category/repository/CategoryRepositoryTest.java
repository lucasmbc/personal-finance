package io.github.lucasmbc.personalfinance.category.repository;

import io.github.lucasmbc.personalfinance.category.entity.Category;
import io.github.lucasmbc.personalfinance.category.entity.CategoryType;
import io.github.lucasmbc.personalfinance.config.AbstractIntegrationTest;
import io.github.lucasmbc.personalfinance.support.TestDataFactory;
import io.github.lucasmbc.personalfinance.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CategoryRepositoryTest extends AbstractIntegrationTest {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldFindCategoriesByTypeAndUserId() {
        // Arrange
        User user = TestDataFactory.createUser(
                entityManager,
                "lucas@example.com"
        );

        TestDataFactory.createCategory(
                entityManager,
                user,
                "Alimentação",
                CategoryType.EXPENSE
        );

        TestDataFactory.createCategory(
                entityManager,
                user,
                "Moradia",
                CategoryType.EXPENSE
        );

        TestDataFactory.createCategory(
                entityManager,
                user,
                "Salário",
                CategoryType.INCOME
        );

        entityManager.flush();

        // Act
        List<Category> result =
                categoryRepository.findAllByUser_IdAndTypeAndActiveTrue(
                        user.getId(),
                        CategoryType.EXPENSE
                );

        // Assert
        assertThat(result).hasSize(2);
        assertThat(result)
                .allMatch(category -> category.getType() == CategoryType.EXPENSE);
    }

    @Test
    void shouldNotReturnCategoriesFromAnotherUser() {
        // Arrange
        User user1 = TestDataFactory.createUser(
                entityManager,
                "user1@example.com"
        );

        User user2 = TestDataFactory.createUser(
                entityManager,
                "user2@example.com"
        );

        TestDataFactory.createCategory(
                entityManager,
                user1,
                "Alimentação",
                CategoryType.EXPENSE
        );

        TestDataFactory.createCategory(
                entityManager,
                user2,
                "Alimentação",
                CategoryType.EXPENSE
        );

        entityManager.flush();

        // Act
        List<Category> result =
                categoryRepository.findAllByUser_IdAndActiveTrue(user1.getId());

        // Assert
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getUser().getId())
                .isEqualTo(user1.getId());
    }
}