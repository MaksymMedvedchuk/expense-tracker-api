package com.example.expensetracker.common;

/**
 * The operation contradicts the current state of the data, such as a duplicate or a reference still in use.
 */
public abstract class ConflictException extends DomainException {

    protected ConflictException(String message) {
        super(message);
    }
}
