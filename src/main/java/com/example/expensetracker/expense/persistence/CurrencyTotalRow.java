package com.example.expensetracker.expense.persistence;

import java.math.BigDecimal;

/**
 * One row of the "sum per currency" query, before it is turned into the domain Money.
 */
record CurrencyTotalRow(String currency, BigDecimal total) {
}
