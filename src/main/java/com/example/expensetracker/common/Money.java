package com.example.expensetracker.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

public record Money(BigDecimal amount, Currency currency) {

    public Money {
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        amount = withCurrencyScale(amount, currency);
    }

    public static Money of(String amount, String currencyCode) {
        return new Money(new BigDecimal(amount), Currency.getInstance(currencyCode));
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    public Money divide(long divisor) {
        BigDecimal quotient = amount.divide(
                BigDecimal.valueOf(divisor), currency.getDefaultFractionDigits(), RoundingMode.HALF_EVEN);
        return new Money(quotient, currency);
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    /**
     * Pads the amount with zeros up to the currency scale. Extra non-zero digits are rejected instead of rounded,
     * so the stored amount is always the one that was given.
     */
    private static BigDecimal withCurrencyScale(BigDecimal amount, Currency currency) {
        int fractionDigits = currency.getDefaultFractionDigits();
        if (amount.stripTrailingZeros().scale() > fractionDigits) {
            throw new BusinessRuleViolationException(
                    currency + " allows at most " + fractionDigits + " decimal places, but was: " + amount);
        }
        return amount.setScale(fractionDigits);
    }

    private void requireSameCurrency(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException(
                    "currencies must match: " + currency + " and " + other.currency);
        }
    }
}
