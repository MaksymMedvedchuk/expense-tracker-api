package com.example.expensetracker.expense;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExpenseFilterTest {

    private static final LocalDate FROM = LocalDate.of(2026, 11, 1);
    private static final LocalDate TO = LocalDate.of(2026, 11, 30);

    @Test
    void constructor_shouldThrowException_whenFromIsAfterTo() {
        assertThatThrownBy(() -> new ExpenseFilter(TO, FROM, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("from must not be after to: 2026-11-30 > 2026-11-01");
    }
}
