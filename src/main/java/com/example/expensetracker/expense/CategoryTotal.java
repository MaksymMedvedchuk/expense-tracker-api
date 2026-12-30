package com.example.expensetracker.expense;

import com.example.expensetracker.category.Category;
import com.example.expensetracker.common.Money;

import java.util.Objects;

/**
 * Sum of the expenses of one category in one currency over a period.
 */
public record CategoryTotal(Category category, Money total) {

    public CategoryTotal {
        Objects.requireNonNull(category, "category must not be null");
        Objects.requireNonNull(total, "total must not be null");
    }
}
