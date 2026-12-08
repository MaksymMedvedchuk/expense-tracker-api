package com.example.expensetracker.common;

/**
 * The requested object does not exist.
 */
public abstract class NotFoundException extends DomainException {

    protected NotFoundException(String message) {
        super(message);
    }
}
