package com.example.expensetracker.expense.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data generates the implementation; used only by {@link JpaExpenseRepository}.
 * The entity graph loads each expense's category in the same query, so mapping to the domain
 * needs no extra query per expense (no N+1) and works after the transaction has ended.
 * The sums are grouped by currency, so amounts in different currencies are never added together.
 */
interface ExpenseEntityRepository extends JpaRepository<ExpenseEntity, UUID>, JpaSpecificationExecutor<ExpenseEntity> {

    @Override
    @EntityGraph(attributePaths = "category")
    Optional<ExpenseEntity> findById(UUID id);

    @Override
    @EntityGraph(attributePaths = "category")
    Page<ExpenseEntity> findAll(Specification<ExpenseEntity> specification, Pageable pageable);

    @Query("""
            select new com.example.expensetracker.expense.persistence.CurrencyTotalRow(e.currency, sum(e.amount))
            from ExpenseEntity e
            where e.date between :from and :to
            group by e.currency
            order by e.currency
            """)
    List<CurrencyTotalRow> sumBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select new com.example.expensetracker.expense.persistence.CategoryTotalRow(
                c.id, c.name, c.type, e.currency, sum(e.amount))
            from ExpenseEntity e join e.category c
            where e.date between :from and :to
            group by c.id, c.name, c.type, e.currency
            order by e.currency, c.name
            """)
    List<CategoryTotalRow> sumByCategoryBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    boolean existsByCategoryId(UUID categoryId);
}
