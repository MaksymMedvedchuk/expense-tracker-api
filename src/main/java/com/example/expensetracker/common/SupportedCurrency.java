package com.example.expensetracker.common;

/**
 * Currencies the application accepts from clients.
 */
public enum SupportedCurrency {
    UAH,
    USD,
    EUR;

    public static boolean isSupported(String code) {
        for (SupportedCurrency currency : values()) {
            if (currency.name().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
