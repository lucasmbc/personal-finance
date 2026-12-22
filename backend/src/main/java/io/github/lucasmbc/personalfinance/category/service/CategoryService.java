package io.github.lucasmbc.personalfinance.category.service;

import io.github.lucasmbc.personalfinance.category.entity.Category;
import io.github.lucasmbc.personalfinance.category.entity.CategoryType;
import io.github.lucasmbc.personalfinance.category.repository.CategoryRepository;
import io.github.lucasmbc.personalfinance.common.exception.BusinessException;
import io.github.lucasmbc.personalfinance.common.exception.DuplicateResourceException;
import io.github.lucasmbc.personalfinance.common.exception.ResourceNotFoundException;
import io.github.lucasmbc.personalfinance.user.entity.User;
import io.github.lucasmbc.personalfinance.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    @Transactional
    public Category create(
            UUID userId,
            String name,
            CategoryType type,
            String description,
            String color,
            String icon
    ) {

        User user = findActiveUser(userId);

        validateCategory(name, type);

        String normalizedName = name.trim();

        if (categoryRepository.existsByNameIgnoreCaseAndTypeAndUser_Id(
                normalizedName, type, userId
        )) {
            throw new DuplicateResourceException(
                    "A category with this name and type already exists."
            );
        }

        Category category = new Category(
                user,
                normalizedName,
                type,
                description,
                color,
                icon
        );

        return categoryRepository.save(category);
    }

    @Transactional(readOnly = true)
    public Category findById(UUID categoryId, UUID userId) {

        return categoryRepository
                .findByIdAndUser_Id(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Category not found."
                ));
    }

    @Transactional(readOnly = true)
    public Page<Category> findAll(
            UUID userId,
            Pageable pageable
    ) {

        return categoryRepository.findAllByUser_Id(
                userId, pageable
        );
    }

    @Transactional(readOnly = true)
    public List<Category> findAllActive(UUID userId) {

        return categoryRepository.findAllByUser_IdAndActiveTrue(
                userId
        );
    }

    @Transactional(readOnly = true)
    public List<Category> findAllActiveByType(
            UUID userId,
            CategoryType type
    ) {

        if (type == null) {
            throw new BusinessException(
                    "Category type is required."
            );
        }

        return categoryRepository
                .findAllByUser_IdAndTypeAndActiveTrue(userId, type);
    }

    @Transactional
    public Category update(
            UUID categoryId,
            UUID userId,
            String name,
            String description,
            String color,
            String icon
    ) {

        Category category = findActiveCategory(categoryId, userId);

        validateCategory(name, category.getType());

        String normalizedName = name.trim();

        if (categoryRepository.existsByNameIgnoreCaseAndTypeAndUser_Id(
                normalizedName, category.getType(), userId
        ) && !normalizedName.equalsIgnoreCase(category.getName())) {

            throw new DuplicateResourceException(
                    "A category with this name and type already exists."
            );
        }

        category.update(
                normalizedName,
                description,
                color,
                icon
        );

        return category;
    }

    @Transactional
    public void deactivate(UUID categoryId, UUID userId) {

        Category category = findActiveCategory(categoryId, userId);

        category.deactivate();
    }


    @Transactional
    public void activate(UUID categoryId, UUID userId) {

        findActiveUser(userId);

        Category category = categoryRepository
                .findByIdAndUser_Id(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Category not found."
                ));

        if (category.isActive()) {
            return;
        }

        if (categoryRepository
                .existsByNameIgnoreCaseAndTypeAndUser_IdAndIdNot(
                        category.getName(),
                        category.getType(),
                        userId,
                        categoryId
                )) {

            throw new DuplicateResourceException(
                    "A category with this name and type already exists."
            );
        }

        category.activate();
    }

    private User findActiveUser(UUID userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found."
                ));

        if (!user.isActive()) {
            throw new BusinessException(
                    "Inactive users cannot manage categories."
            );
        }

        return user;
    }

    private Category findActiveCategory(
            UUID categoryId,
            UUID userId
    ) {

        return categoryRepository
                .findByIdAndUser_IdAndActiveTrue(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Active category not found."
                ));
    }

    private void validateCategory(
            String name,
            CategoryType type
    ) {

        if (name == null || name.isBlank()) {
            throw new BusinessException(
                    "Category name is required."
            );
        }

        if (type == null) {
            throw new BusinessException(
                    "Category type is required."
            );
        }
    }
}
