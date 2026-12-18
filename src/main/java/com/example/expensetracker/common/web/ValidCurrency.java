package com.example.expensetracker.common.web;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The value must be the code of a {@link com.example.expensetracker.common.SupportedCurrency}.
 * {@code null} is valid: use {@code @NotNull} to require a value.
 */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidCurrencyValidator.class)
public @interface ValidCurrency {

    String message() default "must be one of the supported currencies: UAH, USD, EUR";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
