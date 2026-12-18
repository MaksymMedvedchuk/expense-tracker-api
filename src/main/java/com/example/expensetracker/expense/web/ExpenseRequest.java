package com.example.expensetracker.expense.web;

import com.example.expensetracker.common.web.ValidCurrency;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ExpenseRequest(
        @NotNull @Positive BigDecimal amount,
        @NotNull @ValidCurrency String currency,
        @NotNull LocalDate date,
        @Size(max = 200) String description,
        @NotNull UUID categoryId) {
}
