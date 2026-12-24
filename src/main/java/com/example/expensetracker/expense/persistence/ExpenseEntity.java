package com.example.expensetracker.expense.persistence;

import com.example.expensetracker.category.persistence.CategoryEntity;
import com.example.expensetracker.common.Money;
import com.example.expensetracker.expense.Expense;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.UUID;

/**
 * Row of the {@code expenses} table; the business rules live in the domain {@link Expense}.
 */
@Entity
@Table(name = "expenses")
class ExpenseEntity {

    /**
     * Assigned by the domain when the expense is recorded, so there is no {@code @GeneratedValue}.
     */
    @Id
    private UUID id;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    /**
     * Mapped as CHAR because the column is {@code char(3)}; schema validation rejects the default VARCHAR.
     */
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "expense_date", nullable = false)
    private LocalDate date;

    @Column(length = 200)
    private String description;

    /**
     * Lazy, so a query loads the category only when asked to; the repository asks with an entity graph.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private CategoryEntity category;

    /**
     * Required by JPA, which creates the object first and then fills the fields.
     */
    protected ExpenseEntity() {
    }

    static ExpenseEntity from(Expense expense) {
        ExpenseEntity entity = new ExpenseEntity();
        entity.id = expense.getId();
        entity.amount = expense.getAmount().amount();
        entity.currency = expense.getAmount().currency().getCurrencyCode();
        entity.date = expense.getDate();
        entity.description = expense.getDescription();
        entity.category = CategoryEntity.from(expense.getCategory());
        return entity;
    }

    Expense toDomain() {
        Money money = new Money(amount, Currency.getInstance(currency));
        return Expense.restore(id, money, date, description, category.toDomain());
    }
}
