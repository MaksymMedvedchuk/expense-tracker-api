package com.example.expensetracker.category;

import com.example.expensetracker.common.NotFoundException;

import java.util.UUID;

public class CategoryNotFoundException extends NotFoundException {

    public CategoryNotFoundException(UUID id) {
        super("category with id '" + id + "' not found");
    }
}
