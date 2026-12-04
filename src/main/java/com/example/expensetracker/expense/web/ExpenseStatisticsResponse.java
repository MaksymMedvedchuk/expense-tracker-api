package com.example.expensetracker.expense.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Expense statistics for a period. All amounts share {@code currency}; for a period without expenses
 * {@code currency}, {@code total} and {@code averagePerDay} are {@code null} and {@code byCategory} is empty.
 */
public record ExpenseStatisticsResponse(
        LocalDate from,
        LocalDate to,
        String currency,
        BigDecimal total,
        BigDecimal averagePerDay,
        List<CategoryTotal> byCategory) {

    public record CategoryTotal(UUID categoryId, String categoryName, BigDecimal amount) {
    }
}
