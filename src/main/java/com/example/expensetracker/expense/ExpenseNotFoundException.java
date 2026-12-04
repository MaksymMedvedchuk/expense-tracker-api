package com.example.expensetracker.expense;

import com.example.expensetracker.common.NotFoundException;

import java.util.UUID;

public class ExpenseNotFoundException extends NotFoundException {

    public ExpenseNotFoundException(UUID id) {
        super("expense with id '" + id + "' not found");
    }
}
