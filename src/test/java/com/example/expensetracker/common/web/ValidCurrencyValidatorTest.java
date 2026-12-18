package com.example.expensetracker.common.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ValidCurrencyValidatorTest {

    private final ValidCurrencyValidator validator = new ValidCurrencyValidator();

    @ParameterizedTest
    @ValueSource(strings = {"UAH", "USD", "EUR"})
    void isValid_shouldAccept_whenCurrencyIsSupported(String code) {
        boolean valid = validator.isValid(code, null);

        assertThat(valid).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"GBP", "uah", "", "DOLLAR"})
    void isValid_shouldReject_whenCurrencyIsNotSupported(String code) {
        boolean valid = validator.isValid(code, null);

        assertThat(valid).isFalse();
    }

    @Test
    void isValid_shouldAccept_whenCurrencyIsNull() {
        boolean valid = validator.isValid(null, null);

        assertThat(valid).isTrue();
    }
}
