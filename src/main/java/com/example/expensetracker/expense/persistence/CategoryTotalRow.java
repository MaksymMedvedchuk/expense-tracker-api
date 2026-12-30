package com.example.expensetracker.expense.persistence;

import com.example.expensetracker.category.CategoryType;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * One row of the "sum per category and currency" query, before it is turned into the domain CategoryTotal.
 */
record CategoryTotalRow(UUID categoryId, String categoryName, CategoryType categoryType,
                        String currency, BigDecimal total) {
}
