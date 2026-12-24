package com.example.expensetracker.expense;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Optional criteria for listing expenses; a {@code null} field means "do not filter by it".
 * Period boundaries are inclusive.
 */
public record ExpenseFilter(LocalDate from, LocalDate to, UUID categoryId) {

    public ExpenseFilter {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("from must not be after to: " + from + " > " + to);
        }
    }
}
