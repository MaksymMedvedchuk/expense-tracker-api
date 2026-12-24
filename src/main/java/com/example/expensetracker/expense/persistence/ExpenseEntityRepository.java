package com.example.expensetracker.expense.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data generates the implementation; used only by {@link JpaExpenseRepository}.
 * The entity graph loads each expense's category in the same query, so mapping to the domain
 * needs no extra query per expense (no N+1) and works after the transaction has ended.
 */
interface ExpenseEntityRepository extends JpaRepository<ExpenseEntity, UUID>, JpaSpecificationExecutor<ExpenseEntity> {

    @Override
    @EntityGraph(attributePaths = "category")
    Optional<ExpenseEntity> findById(UUID id);

    @Override
    @EntityGraph(attributePaths = "category")
    Page<ExpenseEntity> findAll(Specification<ExpenseEntity> specification, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    List<ExpenseEntity> findByDateBetween(LocalDate from, LocalDate to);

    boolean existsByCategoryId(UUID categoryId);
}
