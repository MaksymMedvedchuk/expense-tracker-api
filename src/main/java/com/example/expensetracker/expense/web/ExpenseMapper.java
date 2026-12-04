package com.example.expensetracker.expense.web;

import com.example.expensetracker.category.Category;
import com.example.expensetracker.common.Money;
import com.example.expensetracker.expense.Expense;
import com.example.expensetracker.expense.web.ExpenseStatisticsResponse.CategoryTotal;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class ExpenseMapper {

    public Money toMoney(ExpenseRequest request) {
        return new Money(request.amount(), Currency.getInstance(request.currency()));
    }

    public ExpenseResponse toResponse(Expense expense) {
        Money amount = expense.getAmount();
        return new ExpenseResponse(
                expense.getId(),
                amount.amount(),
                amount.currency().getCurrencyCode(),
                expense.getDate(),
                expense.getDescription(),
                expense.getCategory().getId());
    }

    /**
     * Categories are sorted by amount, largest first, so the response order is stable.
     */
    public ExpenseStatisticsResponse toStatisticsResponse(
            LocalDate from, LocalDate to, Optional<Money> total, Optional<Money> averagePerDay,
            Map<Category, Money> totalsByCategory) {
        List<CategoryTotal> byCategory = totalsByCategory.entrySet().stream()
                .map(entry -> new CategoryTotal(
                        entry.getKey().getId(), entry.getKey().getName(), entry.getValue().amount()))
                .sorted(Comparator.comparing(CategoryTotal::amount).reversed())
                .toList();
        return new ExpenseStatisticsResponse(
                from,
                to,
                total.map(money -> money.currency().getCurrencyCode()).orElse(null),
                amountOrNull(total),
                amountOrNull(averagePerDay),
                byCategory);
    }

    private static BigDecimal amountOrNull(Optional<Money> money) {
        return money.map(Money::amount).orElse(null);
    }
}
