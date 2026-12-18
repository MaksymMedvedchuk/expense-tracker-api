package com.example.expensetracker.expense.web;

import com.example.expensetracker.category.Category;
import com.example.expensetracker.category.CategoryType;
import com.example.expensetracker.common.BusinessRuleViolationException;
import com.example.expensetracker.common.Money;
import com.example.expensetracker.common.Page;
import com.example.expensetracker.common.PageRequest;
import com.example.expensetracker.expense.Expense;
import com.example.expensetracker.expense.ExpenseCategoryNotFoundException;
import com.example.expensetracker.expense.ExpenseFilter;
import com.example.expensetracker.expense.ExpenseNotFoundException;
import com.example.expensetracker.expense.ExpenseService;
import com.example.expensetracker.expense.ExpenseStatisticsService;
import com.example.expensetracker.expense.MixedCurrenciesException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExpenseController.class)
@Import(ExpenseMapper.class)
class ExpenseControllerTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-20T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate DATE = LocalDate.of(2026, 11, 15);
    private static final Category FOOD = new Category("Food", CategoryType.VARIABLE);
    private static final Category RENT = new Category("Rent", CategoryType.FIXED);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExpenseService expenseService;

    @MockitoBean
    private ExpenseStatisticsService expenseStatisticsService;

    @Test
    void create_shouldReturn201WithLocation_whenExpenseIsCreated() throws Exception {
        Expense lunch = new Expense(Money.of("150.50", "UAH"), DATE, "Lunch", FOOD, CLOCK);
        when(expenseService.create(Money.of("150.50", "UAH"), DATE, "Lunch", FOOD.getId())).thenReturn(lunch);

        mockMvc.perform(post("/api/v1/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("150.50", "Lunch", FOOD.getId())))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/expenses/" + lunch.getId()))
                .andExpect(content().json(expenseJson(lunch.getId(), "150.50", "Lunch"), JsonCompareMode.STRICT))
                .andExpect(content().string(containsString("\"amount\":150.50")));
    }

    @Test
    void create_shouldReturn400_whenCategoryDoesNotExist() throws Exception {
        UUID missingCategoryId = UUID.randomUUID();
        when(expenseService.create(Money.of("150.50", "UAH"), DATE, "Lunch", missingCategoryId))
                .thenThrow(new ExpenseCategoryNotFoundException(missingCategoryId));

        mockMvc.perform(post("/api/v1/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("150.50", "Lunch", missingCategoryId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("expense category with id '" + missingCategoryId + "' not found"));
    }

    @Test
    void create_shouldReturn400WithInvalidField_whenAmountIsNotPositive() throws Exception {
        mockMvc.perform(post("/api/v1/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("0", "Lunch", FOOD.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().json("""
                        {
                          "type": "about:blank",
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Invalid request content.",
                          "instance": "/api/v1/expenses",
                          "errors": [{"field": "amount", "message": "must be greater than 0"}]
                        }
                        """, JsonCompareMode.STRICT));
        verifyNoInteractions(expenseService);
    }

    @Test
    void create_shouldReturn400WithEveryMissingField_whenRequiredFieldsAreMissing() throws Exception {
        mockMvc.perform(post("/api/v1/expenses").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field",
                        containsInAnyOrder("amount", "currency", "date", "categoryId")));
    }

    @Test
    void create_shouldReturn400WithInvalidField_whenCurrencyIsNotSupported() throws Exception {
        mockMvc.perform(post("/api/v1/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("150.50", "GBP", "Lunch", FOOD.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("currency"))
                .andExpect(jsonPath("$.errors[0].message")
                        .value("must be one of the supported currencies: UAH, USD, EUR"));
    }

    @Test
    void create_shouldReturn400WithInvalidField_whenDescriptionIsTooLong() throws Exception {
        mockMvc.perform(post("/api/v1/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("150.50", "a".repeat(201), FOOD.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("description"))
                .andExpect(jsonPath("$.errors[0].message").value("size must be between 0 and 200"));
    }

    @Test
    void create_shouldReturn400ProblemDetail_whenBodyIsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/v1/expenses").contentType(MediaType.APPLICATION_JSON).content("{\"amount\": "))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(expenseService);
    }

    @Test
    void create_shouldReturn400ProblemDetail_whenDateIsInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("150.50", "Lunch", FOOD.getId()).replace("2026-11-15", "2026-13-01")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(expenseService);
    }

    @Test
    void findById_shouldReturnExpense_whenItExists() throws Exception {
        Expense lunch = new Expense(Money.of("150.50", "UAH"), DATE, "Lunch", FOOD, CLOCK);
        when(expenseService.findById(lunch.getId())).thenReturn(lunch);

        mockMvc.perform(get("/api/v1/expenses/{id}", lunch.getId()))
                .andExpect(status().isOk())
                .andExpect(content().json(expenseJson(lunch.getId(), "150.50", "Lunch"), JsonCompareMode.STRICT));
    }

    @Test
    void findById_shouldReturn404_whenExpenseDoesNotExist() throws Exception {
        UUID missingId = UUID.randomUUID();
        when(expenseService.findById(missingId)).thenThrow(new ExpenseNotFoundException(missingId));

        mockMvc.perform(get("/api/v1/expenses/{id}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().json("""
                        {
                          "type": "about:blank",
                          "title": "Not Found",
                          "status": 404,
                          "detail": "expense with id '%1$s' not found",
                          "instance": "/api/v1/expenses/%1$s"
                        }
                        """.formatted(missingId), JsonCompareMode.STRICT));
    }

    @Test
    void findById_shouldReturn400ProblemDetail_whenIdIsNotUuid() throws Exception {
        mockMvc.perform(get("/api/v1/expenses/{id}", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(expenseService);
    }

    @Test
    void findById_shouldReturn500WithoutInternalMessage_whenUnexpectedErrorOccurs() throws Exception {
        UUID id = UUID.randomUUID();
        when(expenseService.findById(id))
                .thenThrow(new IllegalStateException("connection refused: db-password=secret"));

        mockMvc.perform(get("/api/v1/expenses/{id}", id))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().json("""
                        {
                          "type": "about:blank",
                          "title": "Internal Server Error",
                          "status": 500,
                          "detail": "Internal server error",
                          "instance": "/api/v1/expenses/%s"
                        }
                        """.formatted(id), JsonCompareMode.STRICT))
                .andExpect(content().string(not(containsString("db-password"))));
    }

    @Test
    void findAll_shouldReturnPageOfExpenses_whenFiltersAndPageAreGiven() throws Exception {
        Expense lunch = new Expense(Money.of("150.50", "UAH"), DATE, "Lunch", FOOD, CLOCK);
        ExpenseFilter filter = new ExpenseFilter(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), FOOD.getId());
        PageRequest pageRequest = new PageRequest(1, 2);
        when(expenseService.findAll(filter, pageRequest)).thenReturn(new Page<>(List.of(lunch), pageRequest, 3));

        mockMvc.perform(get("/api/v1/expenses")
                        .param("from", "2026-11-01")
                        .param("to", "2026-11-30")
                        .param("categoryId", FOOD.getId().toString())
                        .param("page", "1")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"content": [%s], "page": 1, "size": 2, "totalElements": 3, "totalPages": 2}
                        """.formatted(expenseJson(lunch.getId(), "150.50", "Lunch")), JsonCompareMode.STRICT));
    }

    @Test
    void findAll_shouldUseFirstPageOfFiveWithoutFilters_whenNoParamsAreGiven() throws Exception {
        PageRequest defaultPageRequest = new PageRequest(0, 5);
        when(expenseService.findAll(new ExpenseFilter(null, null, null), defaultPageRequest))
                .thenReturn(new Page<>(List.of(), defaultPageRequest, 0));

        mockMvc.perform(get("/api/v1/expenses"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"content": [], "page": 0, "size": 5, "totalElements": 0, "totalPages": 0}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void findAll_shouldReturn400WithInvalidParameter_whenSizeExceedsMaximum() throws Exception {
        mockMvc.perform(get("/api/v1/expenses").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("size"))
                .andExpect(jsonPath("$.errors[0].message").value("must be less than or equal to 100"));
    }

    @Test
    void findAll_shouldReturn400WithInvalidParameter_whenPageIsNegative() throws Exception {
        mockMvc.perform(get("/api/v1/expenses").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("page"))
                .andExpect(jsonPath("$.errors[0].message").value("must be greater than or equal to 0"));
    }

    @Test
    void findAll_shouldReturn400WithInvalidParameter_whenSizeIsZero() throws Exception {
        mockMvc.perform(get("/api/v1/expenses").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("size"))
                .andExpect(jsonPath("$.errors[0].message").value("must be greater than or equal to 1"));
    }

    @Test
    void update_shouldReturnUpdatedExpense_whenExpenseExists() throws Exception {
        Expense expense = new Expense(Money.of("150.50", "UAH"), DATE, "Lunch", FOOD, CLOCK);
        expense.update(Money.of("200.00", "UAH"), DATE, "Dinner", FOOD, CLOCK);
        when(expenseService.update(expense.getId(), Money.of("200.00", "UAH"), DATE, "Dinner", FOOD.getId()))
                .thenReturn(expense);

        mockMvc.perform(put("/api/v1/expenses/{id}", expense.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("200.00", "Dinner", FOOD.getId())))
                .andExpect(status().isOk())
                .andExpect(content().json(expenseJson(expense.getId(), "200.00", "Dinner"), JsonCompareMode.STRICT))
                .andExpect(content().string(containsString("\"amount\":200.00")));
    }

    @Test
    void update_shouldReturn400WithInvalidField_whenAmountIsMissing() throws Exception {
        mockMvc.perform(put("/api/v1/expenses/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("null", "Lunch", FOOD.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("amount"))
                .andExpect(jsonPath("$.errors[0].message").value("must not be null"));
        verifyNoInteractions(expenseService);
    }

    @Test
    void update_shouldReturn404_whenExpenseDoesNotExist() throws Exception {
        UUID missingId = UUID.randomUUID();
        when(expenseService.update(missingId, Money.of("200.00", "UAH"), DATE, "Dinner", FOOD.getId()))
                .thenThrow(new ExpenseNotFoundException(missingId));

        mockMvc.perform(put("/api/v1/expenses/{id}", missingId).contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("200.00", "Dinner", FOOD.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("expense with id '" + missingId + "' not found"));
    }

    @Test
    void update_shouldReturn400_whenCategoryDoesNotExist() throws Exception {
        UUID expenseId = UUID.randomUUID();
        UUID missingCategoryId = UUID.randomUUID();
        when(expenseService.update(expenseId, Money.of("200.00", "UAH"), DATE, "Dinner", missingCategoryId))
                .thenThrow(new ExpenseCategoryNotFoundException(missingCategoryId));

        mockMvc.perform(put("/api/v1/expenses/{id}", expenseId).contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson("200.00", "Dinner", missingCategoryId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("expense category with id '" + missingCategoryId + "' not found"));
    }

    @Test
    void delete_shouldReturn204_whenExpenseExists() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/expenses/{id}", id))
                .andExpect(status().isNoContent());

        verify(expenseService).delete(id);
    }

    @Test
    void delete_shouldReturn404_whenExpenseDoesNotExist() throws Exception {
        UUID missingId = UUID.randomUUID();
        doThrow(new ExpenseNotFoundException(missingId)).when(expenseService).delete(missingId);

        mockMvc.perform(delete("/api/v1/expenses/{id}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("expense with id '" + missingId + "' not found"));
    }

    @Test
    void statistics_shouldReturnTotalsWithCategoriesSortedByAmount_whenPeriodHasExpenses() throws Exception {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 30);
        when(expenseStatisticsService.totalFor(from, to)).thenReturn(Optional.of(Money.of("4500", "UAH")));
        when(expenseStatisticsService.averagePerDay(from, to)).thenReturn(Optional.of(Money.of("150", "UAH")));
        when(expenseStatisticsService.totalsByCategory(from, to))
                .thenReturn(Map.of(FOOD, Money.of("1500", "UAH"), RENT, Money.of("3000", "UAH")));

        mockMvc.perform(get("/api/v1/expenses/statistics").param("from", "2026-11-01").param("to", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "from": "2026-11-01",
                          "to": "2026-11-30",
                          "currency": "UAH",
                          "total": 4500.00,
                          "averagePerDay": 150.00,
                          "byCategory": [
                            {"categoryId": "%s", "categoryName": "Rent", "amount": 3000.00},
                            {"categoryId": "%s", "categoryName": "Food", "amount": 1500.00}
                          ]
                        }
                        """.formatted(RENT.getId(), FOOD.getId()), JsonCompareMode.STRICT))
                .andExpect(content().string(containsString("\"total\":4500.00")))
                .andExpect(content().string(containsString("\"averagePerDay\":150.00")));
    }

    @Test
    void statistics_shouldReturnNullAmountsAndNoCategories_whenPeriodHasNoExpenses() throws Exception {
        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);
        when(expenseStatisticsService.totalFor(from, to)).thenReturn(Optional.empty());
        when(expenseStatisticsService.averagePerDay(from, to)).thenReturn(Optional.empty());
        when(expenseStatisticsService.totalsByCategory(from, to)).thenReturn(Map.of());

        mockMvc.perform(get("/api/v1/expenses/statistics").param("from", "2026-10-01").param("to", "2026-10-31"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "from": "2026-10-01",
                          "to": "2026-10-31",
                          "currency": null,
                          "total": null,
                          "averagePerDay": null,
                          "byCategory": []
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void statistics_shouldReturn400_whenPeriodBoundIsMissing() throws Exception {
        mockMvc.perform(get("/api/v1/expenses/statistics").param("from", "2026-11-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void statistics_shouldReturn400ProblemDetail_whenDateIsInvalid() throws Exception {
        mockMvc.perform(get("/api/v1/expenses/statistics").param("from", "2026-13-01").param("to", "2026-11-30"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(expenseStatisticsService);
    }

    @Test
    void statistics_shouldReturn400_whenFromIsAfterTo() throws Exception {
        LocalDate from = LocalDate.of(2026, 11, 30);
        LocalDate to = LocalDate.of(2026, 11, 1);
        when(expenseStatisticsService.totalFor(from, to))
                .thenThrow(new BusinessRuleViolationException("from must not be after to: 2026-11-30 > 2026-11-01"));

        mockMvc.perform(get("/api/v1/expenses/statistics").param("from", "2026-11-30").param("to", "2026-11-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("from must not be after to: 2026-11-30 > 2026-11-01"));
    }

    @Test
    void statistics_shouldReturn409_whenExpensesHaveDifferentCurrencies() throws Exception {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 30);
        when(expenseStatisticsService.totalFor(from, to)).thenThrow(
                new MixedCurrenciesException(Currency.getInstance("UAH"), Currency.getInstance("USD")));

        mockMvc.perform(get("/api/v1/expenses/statistics").param("from", "2026-11-01").param("to", "2026-11-30"))
                .andExpect(status().isConflict())
                .andExpect(content().json("""
                        {
                          "type": "about:blank",
                          "title": "Conflict",
                          "status": 409,
                          "detail": "expenses in the period use different currencies: UAH and USD",
                          "instance": "/api/v1/expenses/statistics"
                        }
                        """, JsonCompareMode.STRICT));
    }

    private static String expenseJson(UUID id, String amount, String description) {
        return """
                {"id": "%s", "amount": %s, "currency": "UAH", "date": "2026-11-15",
                 "description": "%s", "categoryId": "%s"}
                """.formatted(id, amount, description, FOOD.getId());
    }

    private static String requestJson(String amount, String description, UUID categoryId) {
        return requestJson(amount, "UAH", description, categoryId);
    }

    private static String requestJson(String amount, String currency, String description, UUID categoryId) {
        return """
                {"amount": %s, "currency": "%s", "date": "2026-11-15", "description": "%s", "categoryId": "%s"}
                """.formatted(amount, currency, description, categoryId);
    }
}
