package com.example.expensetracker.expense;

import com.example.expensetracker.common.BusinessRuleViolationException;

import java.util.UUID;

/**
 * An expense refers to a category that does not exist. Unlike a missing expense, this is invalid input,
 * not a missing resource.
 */
public class ExpenseCategoryNotFoundException extends BusinessRuleViolationException {

    public ExpenseCategoryNotFoundException(UUID categoryId) {
        super("expense category with id '" + categoryId + "' not found");
    }
}
