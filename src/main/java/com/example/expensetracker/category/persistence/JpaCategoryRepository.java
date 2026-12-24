package com.example.expensetracker.category.persistence;

import com.example.expensetracker.category.Category;
import com.example.expensetracker.category.CategoryRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter: implements the domain port {@link CategoryRepository} with PostgreSQL through Spring Data,
 * translating between the domain {@link Category} and {@link CategoryEntity}.
 */
@Repository
class JpaCategoryRepository implements CategoryRepository {

    private final CategoryEntityRepository categoryEntityRepository;

    JpaCategoryRepository(CategoryEntityRepository categoryEntityRepository) {
        this.categoryEntityRepository = Objects.requireNonNull(categoryEntityRepository,
                "categoryEntityRepository must not be null");
    }

    @Override
    public boolean existsByNameIgnoreCase(String name) {
        return categoryEntityRepository.existsByNameIgnoreCase(name);
    }

    @Override
    public boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id) {
        return categoryEntityRepository.existsByNameIgnoreCaseAndIdNot(name, id);
    }

    @Override
    public Category save(Category category) {
        return categoryEntityRepository.save(CategoryEntity.from(category)).toDomain();
    }

    @Override
    public Optional<Category> findById(UUID id) {
        return categoryEntityRepository.findById(id).map(CategoryEntity::toDomain);
    }

    @Override
    public List<Category> findAll() {
        return categoryEntityRepository.findAll(Sort.by("name")).stream()
                .map(CategoryEntity::toDomain)
                .toList();
    }

    @Override
    public void deleteById(UUID id) {
        categoryEntityRepository.deleteById(id);
    }
}
