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

/**
 * Statistics over a period. The database does the summing, grouped by currency; this service
 * enforces that sums in different currencies are never combined.
 */
public class ExpenseStatisticsService {

    private final ExpenseRepository expenseRepository;

    public ExpenseStatisticsService(ExpenseRepository expenseRepository) {
        this.expenseRepository = Objects.requireNonNull(expenseRepository, "expenseRepository must not be null");
    }

    public Optional<Money> totalFor(LocalDate from, LocalDate to) {
        requireValidPeriod(from, to);
        List<Money> totals = expenseRepository.sumBetween(from, to);
        requireSingleCurrency(totals.stream().map(Money::currency));
        return totals.stream().findFirst();
    }

    public Map<Category, Money> totalsByCategory(LocalDate from, LocalDate to) {
        requireValidPeriod(from, to);
        List<CategoryTotal> totals = expenseRepository.sumByCategoryBetween(from, to);
        requireSingleCurrency(totals.stream().map(total -> total.total().currency()));
        return totals.stream()
                .collect(Collectors.toUnmodifiableMap(CategoryTotal::category, CategoryTotal::total));
    }

    public Optional<Money> averagePerDay(LocalDate from, LocalDate to) {
        return totalFor(from, to).map(total -> total.divide(daysInclusive(from, to)));
    }

    private static void requireSingleCurrency(Stream<Currency> currencies) {
        List<Currency> distinct = currencies.distinct().toList();
        if (distinct.size() > 1) {
            throw new MixedCurrenciesException(distinct.get(0), distinct.get(1));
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
