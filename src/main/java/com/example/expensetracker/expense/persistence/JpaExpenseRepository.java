package com.example.expensetracker.expense.persistence;

import com.example.expensetracker.category.Category;
import com.example.expensetracker.common.Money;
import com.example.expensetracker.common.Page;
import com.example.expensetracker.common.PageRequest;
import com.example.expensetracker.expense.CategoryTotal;
import com.example.expensetracker.expense.Expense;
import com.example.expensetracker.expense.ExpenseFilter;
import com.example.expensetracker.expense.ExpenseRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter: implements the domain port {@link ExpenseRepository} with PostgreSQL through Spring Data,
 * translating between the domain {@link Expense} and {@link ExpenseEntity}, and between the domain
 * paging types and Spring Data's.
 */
@Repository
class JpaExpenseRepository implements ExpenseRepository {

    /**
     * Id breaks ties between expenses on the same date, so pages stay stable between requests.
     */
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("date"), Sort.Order.asc("id"));

    private final ExpenseEntityRepository expenseEntityRepository;

    JpaExpenseRepository(ExpenseEntityRepository expenseEntityRepository) {
        this.expenseEntityRepository = Objects.requireNonNull(expenseEntityRepository,
                "expenseEntityRepository must not be null");
    }

    @Override
    public List<Money> sumBetween(LocalDate from, LocalDate to) {
        return expenseEntityRepository.sumBetween(from, to).stream()
                .map(row -> money(row.total(), row.currency()))
                .toList();
    }

    @Override
    public List<CategoryTotal> sumByCategoryBetween(LocalDate from, LocalDate to) {
        return expenseEntityRepository.sumByCategoryBetween(from, to).stream()
                .map(row -> new CategoryTotal(
                        Category.restore(row.categoryId(), row.categoryName(), row.categoryType()),
                        money(row.total(), row.currency())))
                .toList();
    }

    /**
     * Returns the given expense rather than the saved entity mapped back: the entity's category may be
     * an unloaded reference once the transaction has ended.
     */
    @Override
    public Expense save(Expense expense) {
        expenseEntityRepository.save(ExpenseEntity.from(expense));
        return expense;
    }

    @Override
    public Optional<Expense> findById(UUID id) {
        return expenseEntityRepository.findById(id).map(ExpenseEntity::toDomain);
    }

    @Override
    public Page<Expense> findAll(ExpenseFilter filter, PageRequest pageRequest) {
        Pageable pageable = org.springframework.data.domain.PageRequest.of(
                pageRequest.page(), pageRequest.size(), NEWEST_FIRST);
        org.springframework.data.domain.Page<ExpenseEntity> found =
                expenseEntityRepository.findAll(ExpenseSpecifications.matching(filter), pageable);
        List<Expense> content = found.getContent().stream()
                .map(ExpenseEntity::toDomain)
                .toList();
        return new Page<>(content, pageRequest, found.getTotalElements());
    }

    @Override
    public void deleteById(UUID id) {
        expenseEntityRepository.deleteById(id);
    }

    @Override
    public boolean existsByCategoryId(UUID categoryId) {
        return expenseEntityRepository.existsByCategoryId(categoryId);
    }

    private static Money money(BigDecimal amount, String currencyCode) {
        return new Money(amount, Currency.getInstance(currencyCode));
    }
}
