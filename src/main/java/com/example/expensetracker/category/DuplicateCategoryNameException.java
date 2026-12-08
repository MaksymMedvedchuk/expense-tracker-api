package com.example.expensetracker.category;

import com.example.expensetracker.common.ConflictException;

public class DuplicateCategoryNameException extends ConflictException {

    public DuplicateCategoryNameException(String name) {
        super("category with name '" + name + "' already exists");
    }
}
