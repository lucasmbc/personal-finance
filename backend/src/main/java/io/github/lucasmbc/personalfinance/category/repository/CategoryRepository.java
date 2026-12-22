package io.github.lucasmbc.personalfinance.category.repository;

import io.github.lucasmbc.personalfinance.category.entity.Category;
import io.github.lucasmbc.personalfinance.category.entity.CategoryType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    List<Category> findAllByUser_IdAndActiveTrue(UUID userId);

    List<Category> findAllByUser_IdAndTypeAndActiveTrue(
            UUID userId,
            CategoryType type
    );

    Page<Category> findAllByUser_Id(
            UUID userId,
            Pageable pageable
    );

    Optional<Category> findByIdAndUser_Id(
            UUID categoryId,
            UUID userId
    );

    Optional<Category> findByIdAndUser_IdAndActiveTrue(
            UUID categoryId,
            UUID userId
    );

    boolean existsByNameIgnoreCaseAndTypeAndUser_Id(
            String name,
            CategoryType type,
            UUID userId
    );

    boolean existsByNameIgnoreCaseAndTypeAndUser_IdAndIdNot(
            String name,
            CategoryType type,
            UUID userId,
            UUID categoryId
    );
}
