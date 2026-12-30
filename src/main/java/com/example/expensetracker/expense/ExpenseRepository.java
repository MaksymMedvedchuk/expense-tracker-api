package com.example.expensetracker.expense;

import com.example.expensetracker.common.Money;
import com.example.expensetracker.common.Page;
import com.example.expensetracker.common.PageRequest;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExpenseRepository {

    /**
     * Sums the expenses dated within the period, both boundaries included: one sum per currency,
     * ordered by currency code. Returns an empty list when there are no expenses in the period.
     */
    List<Money> sumBetween(LocalDate from, LocalDate to);

    /**
     * Same as {@link #sumBetween(LocalDate, LocalDate)}, but one sum per category and currency.
     */
    List<CategoryTotal> sumByCategoryBetween(LocalDate from, LocalDate to);

    Expense save(Expense expense);

    Optional<Expense> findById(UUID id);

    /**
     * Returns one page of expenses matching the filter, newest first.
     */
    Page<Expense> findAll(ExpenseFilter filter, PageRequest pageRequest);

    void deleteById(UUID id);

    boolean existsByCategoryId(UUID categoryId);
}
