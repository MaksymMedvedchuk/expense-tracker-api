package com.example.expensetracker.expense;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseCategoryUsageTest {

    private static final UUID FOOD_ID = UUID.fromString("5b6c7d8e-9f0a-4b1c-8d2e-3f4a5b6c7d8e");

    @Mock
    private ExpenseRepository expenseRepository;

    @InjectMocks
    private ExpenseCategoryUsage categoryUsage;

    @Test
    void isInUse_shouldReturnTrue_whenCategoryHasExpenses() {
        when(expenseRepository.existsByCategoryId(FOOD_ID)).thenReturn(true);

        boolean inUse = categoryUsage.isInUse(FOOD_ID);

        assertThat(inUse).isTrue();
    }

    @Test
    void isInUse_shouldReturnFalse_whenCategoryHasNoExpenses() {
        when(expenseRepository.existsByCategoryId(FOOD_ID)).thenReturn(false);

        boolean inUse = categoryUsage.isInUse(FOOD_ID);

        assertThat(inUse).isFalse();
    }
}
