package io.github.lucasmbc.personalfinance.category.entity;

import io.github.lucasmbc.personalfinance.config.AbstractIntegrationTest;
import io.github.lucasmbc.personalfinance.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CategoryPersistenceTest extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistCategoryAssociatedWithUser() {
        // Arrange
        User user = new User(
                "Lucas",
                "lucas@example.com",
                "hashed_password"
        );

        entityManager.persist(user);

        Category category = new Category(
                user,
                "Alimentação",
                CategoryType.EXPENSE,
                "Despesas com alimentação",
                "#FF5733",
                "utensils"
        );

        // Act
        entityManager.persist(category);
        entityManager.flush();
        entityManager.clear();

        Category savedCategory =
                entityManager.find(Category.class, category.getId());

        // Assert
        assertThat(savedCategory).isNotNull();
        assertThat(savedCategory.getUser().getId()).isEqualTo(user.getId());
        assertThat(savedCategory.getName()).isEqualTo("Alimentação");
        assertThat(savedCategory.getType()).isEqualTo(CategoryType.EXPENSE);
        assertThat(savedCategory.getColor()).isEqualTo("#FF5733");
        assertThat(savedCategory.isActive()).isTrue();
        assertThat(savedCategory.getCreatedAt()).isNotNull();
    }
}