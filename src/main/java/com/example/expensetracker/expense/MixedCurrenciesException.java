package com.example.expensetracker.expense;

import com.example.expensetracker.common.ConflictException;

import java.util.Currency;

/**
 * Expenses in a period cannot be summed because they use different currencies. The request itself is valid;
 * it is the stored data that conflicts, until currency conversion is supported.
 */
public class MixedCurrenciesException extends ConflictException {

    public MixedCurrenciesException(Currency first, Currency second) {
        super("expenses in the period use different currencies: " + first + " and " + second);
    }
}
