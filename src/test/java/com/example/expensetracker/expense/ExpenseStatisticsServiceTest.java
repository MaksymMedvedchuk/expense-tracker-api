package com.example.expensetracker.expense;

import com.example.expensetracker.category.Category;
import com.example.expensetracker.category.CategoryType;
import com.example.expensetracker.common.BusinessRuleViolationException;
import com.example.expensetracker.common.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseStatisticsServiceTest {

    private static final Category FOOD = new Category("Food", CategoryType.VARIABLE);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-01T00:00:00Z"), ZoneOffset.UTC);

    private static final LocalDate FROM = LocalDate.of(2026, 11, 1);
    private static final LocalDate TO = LocalDate.of(2026, 11, 30);

    @Mock
    private ExpenseRepository expenseRepository;

    private ExpenseStatisticsService service;

    @BeforeEach
    void setUp() {
        service = new ExpenseStatisticsService(expenseRepository);
    }

    @Test
    void constructor_shouldThrowException_whenRepositoryIsNull() {
        assertThatThrownBy(() -> new ExpenseStatisticsService(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("expenseRepository must not be null");
    }

    @Test
    void totalFor_shouldReturnEmpty_whenThereAreNoExpenses() {
        givenExpensesBetween(FROM, TO);

        Optional<Money> total = service.totalFor(FROM, TO);

        assertThat(total).isEmpty();
    }

    @Test
    void totalFor_shouldReturnAmount_whenThereIsOneExpenseInPeriod() {
        Money amount = Money.of("150.00", "UAH");
        givenExpensesBetween(FROM, TO, new Expense(amount, LocalDate.of(2026, 11, 15), "Lunch", FOOD, CLOCK));

        Optional<Money> total = service.totalFor(FROM, TO);

        assertThat(total).contains(amount);
    }

    @Test
    void totalFor_shouldSumAllExpensesInPeriod() {
        givenExpensesBetween(FROM, TO,
                expenseOn(FROM, "100.00"),
                expenseOn(LocalDate.of(2026, 11, 15), "20.00"),
                expenseOn(TO, "3.00"));

        Optional<Money> total = service.totalFor(FROM, TO);

        assertThat(total).contains(Money.of("123.00", "UAH"));
    }

    @Test
    void totalFor_shouldThrowException_whenFromIsAfterTo() {
        assertThatThrownBy(() -> service.totalFor(TO, FROM))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessage("from must not be after to: 2026-11-30 > 2026-11-01");
    }

    @Test
    void totalFor_shouldThrowException_whenExpensesHaveDifferentCurrencies() {
        givenExpensesBetween(FROM, TO,
                new Expense(Money.of("100.00", "UAH"), FROM, "Taxi", FOOD, CLOCK),
                new Expense(Money.of("10.00", "USD"), TO, "Book", FOOD, CLOCK));

        assertThatThrownBy(() -> service.totalFor(FROM, TO))
                .isInstanceOf(MixedCurrenciesException.class)
                .hasMessage("expenses in the period use different currencies: UAH and USD");
    }

    @Test
    void totalsByCategory_shouldReturnEmptyMap_whenThereAreNoExpenses() {
        givenExpensesBetween(FROM, TO);

        Map<Category, Money> totals = service.totalsByCategory(FROM, TO);

        assertThat(totals).isEmpty();
    }

    @Test
    void totalsByCategory_shouldSumExpensesPerCategory_whenExpensesShareCategory() {
        Category food = categoryNamed("Food");
        Category transport = categoryNamed("Transport");
        givenExpensesBetween(FROM, TO,
                expenseIn(food, "150.00"),
                expenseIn(transport, "200.00"),
                expenseIn(food, "300.00"));

        Map<Category, Money> totals = service.totalsByCategory(FROM, TO);

        assertThat(totals).containsExactlyInAnyOrderEntriesOf(Map.of(
                food, Money.of("450.00", "UAH"),
                transport, Money.of("200.00", "UAH")));
    }

    @Test
    void totalsByCategory_shouldThrowException_whenFromIsAfterTo() {
        assertThatThrownBy(() -> service.totalsByCategory(TO, FROM))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessage("from must not be after to: 2026-11-30 > 2026-11-01");
    }

    @Test
    void totalsByCategory_shouldThrowException_whenCategoriesHaveDifferentCurrencies() {
        givenExpensesBetween(FROM, TO,
                new Expense(Money.of("100.00", "UAH"), FROM, "Lunch", categoryNamed("Food"), CLOCK),
                new Expense(Money.of("10.00", "USD"), TO, "Ticket", categoryNamed("Travel"), CLOCK));

        assertThatThrownBy(() -> service.totalsByCategory(FROM, TO))
                .isInstanceOf(MixedCurrenciesException.class)
                .hasMessage("expenses in the period use different currencies: UAH and USD");
    }

    @Test
    void averagePerDay_shouldReturnEmpty_whenThereAreNoExpenses() {
        givenExpensesBetween(FROM, TO);

        Optional<Money> average = service.averagePerDay(FROM, TO);

        assertThat(average).isEmpty();
    }

    @Test
    void averagePerDay_shouldDivideTotalByAllDaysInPeriodIncludingDaysWithoutExpenses() {
        LocalDate tenthDay = FROM.plusDays(9);
        givenExpensesBetween(FROM, tenthDay,
                expenseOn(FROM, "400.00"),
                expenseOn(tenthDay, "600.00"));

        Optional<Money> average = service.averagePerDay(FROM, tenthDay);

        assertThat(average).contains(Money.of("100.00", "UAH"));
    }

    @Test
    void averagePerDay_shouldThrowException_whenFromIsAfterTo() {
        assertThatThrownBy(() -> service.averagePerDay(TO, FROM))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessage("from must not be after to: 2026-11-30 > 2026-11-01");
    }

    private void givenExpensesBetween(LocalDate from, LocalDate to, Expense... expenses) {
        when(expenseRepository.findBetween(from, to)).thenReturn(List.of(expenses));
    }

    private static Expense expenseOn(LocalDate date, String amount) {
        return new Expense(Money.of(amount, "UAH"), date, "Expense", FOOD, CLOCK);
    }

    private static Expense expenseIn(Category category, String amount) {
        return new Expense(Money.of(amount, "UAH"), FROM, "Expense", category, CLOCK);
    }

    private static Category categoryNamed(String name) {
        return new Category(name, CategoryType.VARIABLE);
    }
}
