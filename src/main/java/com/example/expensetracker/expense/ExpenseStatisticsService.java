package com.example.expensetracker.expense;

import com.example.expensetracker.category.Category;
import com.example.expensetracker.common.BusinessRuleViolationException;
import com.example.expensetracker.common.Money;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ExpenseStatisticsService {

    private final ExpenseRepository expenseRepository;

    public ExpenseStatisticsService(ExpenseRepository expenseRepository) {
        this.expenseRepository = Objects.requireNonNull(expenseRepository, "expenseRepository must not be null");
    }

    public Optional<Money> totalFor(LocalDate from, LocalDate to) {
        return expensesWithin(from, to)
                .map(Expense::getAmount)
                .reduce(Money::add);
    }

    public Map<Category, Money> totalsByCategory(LocalDate from, LocalDate to) {
        return expensesWithin(from, to)
                .collect(Collectors.toUnmodifiableMap(Expense::getCategory, Expense::getAmount, Money::add));
    }

    public Optional<Money> averagePerDay(LocalDate from, LocalDate to) {
        return totalFor(from, to).map(total -> total.divide(daysInclusive(from, to)));
    }

    private Stream<Expense> expensesWithin(LocalDate from, LocalDate to) {
        requireValidPeriod(from, to);
        List<Expense> within = expenseRepository.findBetween(from, to);
        requireSingleCurrency(within);
        return within.stream();
    }

    private static void requireSingleCurrency(List<Expense> expenses) {
        List<Currency> currencies = expenses.stream()
                .map(expense -> expense.getAmount().currency())
                .distinct()
                .toList();
        if (currencies.size() > 1) {
            throw new MixedCurrenciesException(currencies.get(0), currencies.get(1));
        }
    }

    private static void requireValidPeriod(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new BusinessRuleViolationException("from must not be after to: " + from + " > " + to);
        }
    }

    private static long daysInclusive(LocalDate from, LocalDate to) {
        return ChronoUnit.DAYS.between(from, to) + 1;
    }
}
