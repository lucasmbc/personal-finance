package io.github.lucasmbc.personalfinance.category.service;

import io.github.lucasmbc.personalfinance.category.entity.Category;
import io.github.lucasmbc.personalfinance.category.entity.CategoryType;
import io.github.lucasmbc.personalfinance.category.repository.CategoryRepository;
import io.github.lucasmbc.personalfinance.common.exception.BusinessException;
import io.github.lucasmbc.personalfinance.common.exception.DuplicateResourceException;
import io.github.lucasmbc.personalfinance.common.exception.ResourceNotFoundException;
import io.github.lucasmbc.personalfinance.user.entity.User;
import io.github.lucasmbc.personalfinance.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CategoryService categoryService;

    private User user;
    private Category category;

    private final UUID userId = UUID.randomUUID();
    private final UUID categoryId = UUID.randomUUID();

    private static final String CATEGORY_NAME = "Food";

    @BeforeEach
    void setUp() {

        user = new User(
                "John Doe",
                "john@example.com",
                "hashed_password"
        );

        category = new Category(
                user,
                CATEGORY_NAME,
                CategoryType.EXPENSE,
                "Food expenses",
                "#FF5733",
                "utensils"
        );
    }

    @Test
    @DisplayName("Should create category successfully")
    void create_ShouldCreateCategorySuccessfully() {

        // Given
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        given(categoryRepository
                .existsByNameIgnoreCaseAndTypeAndUser_Id(
                        CATEGORY_NAME,
                        CategoryType.EXPENSE,
                        userId
                ))
                .willReturn(false);

        given(categoryRepository.save(any(Category.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // When
        Category result = categoryService.create(
                userId,
                CATEGORY_NAME,
                CategoryType.EXPENSE,
                "Food expenses",
                "#FF5733",
                "utensils"
        );

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo(CATEGORY_NAME);
        assertThat(result.getType()).isEqualTo(CategoryType.EXPENSE);
        assertThat(result.getUser()).isEqualTo(user);

        then(categoryRepository).should()
                .save(any(Category.class));
    }

    @Test
    @DisplayName("Should normalize category name")
    void create_ShouldNormalizeCategoryName() {

        // Given
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        given(categoryRepository
                .existsByNameIgnoreCaseAndTypeAndUser_Id(
                        CATEGORY_NAME, CategoryType.EXPENSE, userId
                ))
                .willReturn(false);

        given(categoryRepository.save(any(Category.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // When
        Category result = categoryService.create(
                userId,
                "  Food  ",
                CategoryType.EXPENSE,
                null,
                null,
                null
        );

        // Then
        assertThat(result.getName()).isEqualTo(CATEGORY_NAME);
    }

    @Test
    @DisplayName("Should throw exception when category name already exists")
    void create_ShouldThrowExceptionWhenNameAlreadyExists() {

        // Given
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        given(categoryRepository
                .existsByNameIgnoreCaseAndTypeAndUser_Id(
                        CATEGORY_NAME,
                        CategoryType.EXPENSE,
                        userId
                ))
                .willReturn(true);

        // When
        assertThatThrownBy(() ->
                categoryService.create(
                        userId,
                        CATEGORY_NAME,
                        CategoryType.EXPENSE,
                        null,
                        null,
                        null
                )
        )
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage(
                        "A category with this name and type already exists."
                );

        // Then
        then(categoryRepository).should(never())
                .save(any(Category.class));
    }

    @Test
    @DisplayName("Should throw exception when user does not exist")
    void create_ShouldThrowExceptionWhenUserDoesNotExist() {

        // Given
        given(userRepository.findById(userId))
                .willReturn(Optional.empty());

        // When
        assertThatThrownBy(() ->
                categoryService.create(
                        userId,
                        CATEGORY_NAME,
                        CategoryType.EXPENSE,
                        null,
                        null,
                        null
                )
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User not found.");

        // Then
        then(categoryRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw exception when user is inactive")
    void create_ShouldThrowExceptionWhenUserIsInactive() {

        // Given
        user.deactivate();

        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // When
        assertThatThrownBy(() ->
                categoryService.create(
                        userId,
                        CATEGORY_NAME,
                        CategoryType.EXPENSE,
                        null,
                        null,
                        null
                )
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage(
                        "Inactive users cannot manage categories."
                );

        // Then
        then(categoryRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw exception when category name is blank")
    void create_ShouldThrowExceptionWhenNameIsBlank() {

        // Given
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // When
        assertThatThrownBy(() ->
                categoryService.create(
                        userId,
                        " ",
                        CategoryType.EXPENSE,
                        null,
                        null,
                        null
                )
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Category name is required.");

        // Then
        then(categoryRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw exception when category type is null")
    void create_ShouldThrowExceptionWhenTypeIsNull() {

        // Given
        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        // When
        assertThatThrownBy(() ->
                categoryService.create(
                        userId,
                        CATEGORY_NAME,
                        null,
                        null,
                        null,
                        null
                )
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Category type is required.");

        // Then
        then(categoryRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should find category by id")
    void findById_ShouldReturnCategory() {

        // Given
        given(categoryRepository.findByIdAndUser_Id(categoryId, userId))
                .willReturn(Optional.of(category));

        // When
        Category result = categoryService.findById(categoryId, userId);

        // Then
        assertThat(result).isEqualTo(category);
    }

    @Test
    @DisplayName("Should throw exception when category does not belong to user")
    void findById_ShouldThrowExceptionWhenCategoryDoesNotBelongToUser() {

        // Given
        given(categoryRepository.findByIdAndUser_Id(categoryId, userId))
                .willReturn(Optional.empty());

        // When
        assertThatThrownBy(() ->
                categoryService.findById(categoryId, userId)
        )
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Category not found.");
    }

    @Test
    @DisplayName("Should return all categories")
    void findAll_ShouldReturnCategories() {

        // Given
        Pageable pageable = PageRequest.of(0, 10);

        Page<Category> expectedPage = new PageImpl<>(
                List.of(category), pageable, 1
        );

        given(categoryRepository.findAllByUser_Id(userId, pageable))
                .willReturn(expectedPage);

        // When
        Page<Category> result = categoryService.findAll(
                userId, pageable
        );

        // Then
        assertThat(result).isEqualTo(expectedPage);
        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("Should return active categories")
    void findAllActive_ShouldReturnActiveCategories() {

        // Given
        given(categoryRepository.findAllByUser_IdAndActiveTrue(userId))
                .willReturn(List.of(category));

        // When
        List<Category> result = categoryService.findAllActive(userId);

        // Then
        assertThat(result).hasSize(1);
        assertThat(result.getFirst()).isEqualTo(category);
    }

    @Test
    @DisplayName("Should return active categories by type")
    void findAllActiveByType_ShouldReturnCategoriesByType() {

        // Given
        given(categoryRepository
                .findAllByUser_IdAndTypeAndActiveTrue(
                        userId, CategoryType.EXPENSE
                ))
                .willReturn(List.of(category));

        // When
        List<Category> result = categoryService.findAllActiveByType(
                userId, CategoryType.EXPENSE
        );

        // Then
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getType())
                .isEqualTo(CategoryType.EXPENSE);
    }

    @Test
    @DisplayName("Should throw exception when category type filter is null")
    void findAllActiveByType_ShouldThrowExceptionWhenTypeIsNull() {

        // When
        assertThatThrownBy(() ->
                categoryService.findAllActiveByType(userId, null)
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Category type is required.");

        // Then
        then(categoryRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should update category successfully")
    void update_ShouldUpdateCategorySuccessfully() {

        // Given
        String newName = "Groceries";

        given(categoryRepository
                .findByIdAndUser_IdAndActiveTrue(categoryId, userId))
                .willReturn(Optional.of(category));

        given(categoryRepository
                .existsByNameIgnoreCaseAndTypeAndUser_Id(
                        newName,
                        CategoryType.EXPENSE,
                        userId
                ))
                .willReturn(false);

        // When
        Category result = categoryService.update(
                categoryId,
                userId,
                newName,
                "Grocery expenses",
                "#00FF00",
                "shopping-cart"
        );

        // Then
        assertThat(result.getName()).isEqualTo(newName);
        assertThat(result.getDescription())
                .isEqualTo("Grocery expenses");
        assertThat(result.getColor()).isEqualTo("#00FF00");
        assertThat(result.getIcon()).isEqualTo("shopping-cart");
    }

    @Test
    @DisplayName("Should throw exception when updating to an existing category name")
    void update_ShouldThrowExceptionWhenNameAlreadyExists() {

        // Given
        String newName = "Groceries";

        given(categoryRepository
                .findByIdAndUser_IdAndActiveTrue(categoryId, userId))
                .willReturn(Optional.of(category));

        given(categoryRepository
                .existsByNameIgnoreCaseAndTypeAndUser_Id(
                        newName,
                        CategoryType.EXPENSE,
                        userId
                ))
                .willReturn(true);

        // When
        assertThatThrownBy(() ->
                categoryService.update(
                        categoryId,
                        userId,
                        newName,
                        null,
                        null,
                        null
                )
        )
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage(
                        "A category with this name and type already exists."
                );

        // Then
        assertThat(category.getName()).isEqualTo(CATEGORY_NAME);
    }

    @Test
    @DisplayName("Should deactivate category")
    void deactivate_ShouldDeactivateCategory() {

        // Given
        given(categoryRepository
                .findByIdAndUser_IdAndActiveTrue(categoryId, userId))
                .willReturn(Optional.of(category));

        // When
        categoryService.deactivate(categoryId, userId);

        // Then
        assertThat(category.isActive()).isFalse();
    }

    @Test
    @DisplayName("Should activate category")
    void activate_ShouldActivateCategory() {

        // Given
        category.deactivate();

        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        given(categoryRepository.findByIdAndUser_Id(categoryId, userId))
                .willReturn(Optional.of(category));

        given(categoryRepository
                .existsByNameIgnoreCaseAndTypeAndUser_IdAndIdNot(
                        CATEGORY_NAME,
                        CategoryType.EXPENSE,
                        userId,
                        categoryId
                ))
                .willReturn(false);

        // When
        categoryService.activate(categoryId, userId);

        // Then
        assertThat(category.isActive()).isTrue();
    }

    @Test
    @DisplayName("Should throw exception when activating category with duplicate name")
    void activate_ShouldThrowExceptionWhenNameAlreadyExists() {

        // Given
        category.deactivate();

        given(userRepository.findById(userId))
                .willReturn(Optional.of(user));

        given(categoryRepository.findByIdAndUser_Id(categoryId, userId))
                .willReturn(Optional.of(category));

        given(categoryRepository
                .existsByNameIgnoreCaseAndTypeAndUser_IdAndIdNot(
                        CATEGORY_NAME,
                        CategoryType.EXPENSE,
                        userId,
                        categoryId
                ))
                .willReturn(true);

        // When
        assertThatThrownBy(() ->
                categoryService.activate(categoryId, userId)
        )
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage(
                        "A category with this name and type already exists."
                );

        // Then
        assertThat(category.isActive()).isFalse();
    }
}