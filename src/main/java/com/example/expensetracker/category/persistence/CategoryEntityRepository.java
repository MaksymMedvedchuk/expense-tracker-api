package com.example.expensetracker.category.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

/**
 * Spring Data generates the implementation. Used only by {@link JpaCategoryRepository}, so the services
 * never see JPA entities or the many methods of {@link JpaRepository}.
 */
interface CategoryEntityRepository extends JpaRepository<CategoryEntity, UUID> {

    /*
     * The queries are written by hand so that they compare lower(name), which matches the unique
     * index ux_categories_name; a derived query would compare upper(name) and skip the index.
     */
    @Query("select count(c) > 0 from CategoryEntity c where lower(c.name) = lower(:name)")
    boolean existsByNameIgnoreCase(@Param("name") String name);

    @Query("select count(c) > 0 from CategoryEntity c where lower(c.name) = lower(:name) and c.id <> :id")
    boolean existsByNameIgnoreCaseAndIdNot(@Param("name") String name, @Param("id") UUID id);
}
