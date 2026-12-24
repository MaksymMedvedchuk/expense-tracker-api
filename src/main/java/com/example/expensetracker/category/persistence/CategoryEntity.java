package com.example.expensetracker.category.persistence;

import com.example.expensetracker.category.Category;
import com.example.expensetracker.category.CategoryType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Row of the {@code categories} table. Holds no business rules: those live in the domain
 * {@link Category}, which this class is mapped to and from. Public because expense entities reference it.
 */
@Entity
@Table(name = "categories")
public class CategoryEntity {

    /**
     * Assigned by the domain when the category is created, so there is no {@code @GeneratedValue}.
     */
    @Id
    private UUID id;

    @Column(nullable = false, length = 50)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CategoryType type;

    /**
     * Required by JPA, which creates the object first and then fills the fields.
     */
    protected CategoryEntity() {
    }

    private CategoryEntity(UUID id, String name, CategoryType type) {
        this.id = id;
        this.name = name;
        this.type = type;
    }

    public static CategoryEntity from(Category category) {
        return new CategoryEntity(category.getId(), category.getName(), category.getType());
    }

    public Category toDomain() {
        return Category.restore(id, name, type);
    }
}
