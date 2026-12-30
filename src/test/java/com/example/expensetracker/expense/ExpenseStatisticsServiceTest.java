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

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseStatisticsServiceTest {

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
        givenTotalsBetween(FROM, TO);

        Optional<Money> total = service.totalFor(FROM, TO);

        assertThat(total).isEmpty();
    }

    @Test
    void totalFor_shouldReturnSum_whenAllExpensesShareCurrency() {
        Money sum = Money.of("123.00", "UAH");
        givenTotalsBetween(FROM, TO, sum);

        Optional<Money> total = service.totalFor(FROM, TO);

        assertThat(total).contains(sum);
    }

    @Test
    void totalFor_shouldThrowException_whenFromIsAfterTo() {
        assertThatThrownBy(() -> service.totalFor(TO, FROM))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessage("from must not be after to: 2026-11-30 > 2026-11-01");
    }

    @Test
    void totalFor_shouldThrowException_whenExpensesHaveDifferentCurrencies() {
        givenTotalsBetween(FROM, TO, Money.of("100.00", "UAH"), Money.of("10.00", "USD"));

        assertThatThrownBy(() -> service.totalFor(FROM, TO))
                .isInstanceOf(MixedCurrenciesException.class)
                .hasMessage("expenses in the period use different currencies: UAH and USD");
    }

    @Test
    void totalsByCategory_shouldReturnEmptyMap_whenThereAreNoExpenses() {
        givenCategoryTotalsBetween(FROM, TO);

        Map<Category, Money> totals = service.totalsByCategory(FROM, TO);

        assertThat(totals).isEmpty();
    }

    @Test
    void totalsByCategory_shouldReturnSumPerCategory_whenAllExpensesShareCurrency() {
        Category food = categoryNamed("Food");
        Category transport = categoryNamed("Transport");
        givenCategoryTotalsBetween(FROM, TO,
                new CategoryTotal(food, Money.of("450.00", "UAH")),
                new CategoryTotal(transport, Money.of("200.00", "UAH")));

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
        givenCategoryTotalsBetween(FROM, TO,
                new CategoryTotal(categoryNamed("Food"), Money.of("100.00", "UAH")),
                new CategoryTotal(categoryNamed("Travel"), Money.of("10.00", "USD")));

        assertThatThrownBy(() -> service.totalsByCategory(FROM, TO))
                .isInstanceOf(MixedCurrenciesException.class)
                .hasMessage("expenses in the period use different currencies: UAH and USD");
    }

    @Test
    void averagePerDay_shouldReturnEmpty_whenThereAreNoExpenses() {
        givenTotalsBetween(FROM, TO);

        Optional<Money> average = service.averagePerDay(FROM, TO);

        assertThat(average).isEmpty();
    }

    @Test
    void averagePerDay_shouldDivideTotalByAllDaysInPeriodIncludingDaysWithoutExpenses() {
        LocalDate tenthDay = FROM.plusDays(9);
        givenTotalsBetween(FROM, tenthDay, Money.of("1000.00", "UAH"));

        Optional<Money> average = service.averagePerDay(FROM, tenthDay);

        assertThat(average).contains(Money.of("100.00", "UAH"));
    }

    @Test
    void averagePerDay_shouldThrowException_whenFromIsAfterTo() {
        assertThatThrownBy(() -> service.averagePerDay(TO, FROM))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessage("from must not be after to: 2026-11-30 > 2026-11-01");
    }

    private void givenTotalsBetween(LocalDate from, LocalDate to, Money... totals) {
        when(expenseRepository.sumBetween(from, to)).thenReturn(List.of(totals));
    }

    private void givenCategoryTotalsBetween(LocalDate from, LocalDate to, CategoryTotal... totals) {
        when(expenseRepository.sumByCategoryBetween(from, to)).thenReturn(List.of(totals));
    }

    private static Category categoryNamed(String name) {
        return new Category(name, CategoryType.VARIABLE);
    }
}
