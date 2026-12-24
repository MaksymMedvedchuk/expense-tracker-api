package com.example.expensetracker.expense.persistence;

import com.example.expensetracker.expense.ExpenseFilter;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Turns an {@link ExpenseFilter} into a query condition. Each criterion is a separate
 * {@link Specification}, and only the criteria that are set are combined, so an empty filter
 * matches every expense.
 */
final class ExpenseSpecifications {

    private ExpenseSpecifications() {
    }

    static Specification<ExpenseEntity> matching(ExpenseFilter filter) {
        List<Specification<ExpenseEntity>> criteria = new ArrayList<>();
        if (filter.from() != null) {
            criteria.add(onOrAfter(filter.from()));
        }
        if (filter.to() != null) {
            criteria.add(onOrBefore(filter.to()));
        }
        if (filter.categoryId() != null) {
            criteria.add(inCategory(filter.categoryId()));
        }
        return Specification.allOf(criteria);
    }

    private static Specification<ExpenseEntity> onOrAfter(LocalDate from) {
        return (root, query, builder) -> builder.greaterThanOrEqualTo(root.get("date"), from);
    }

    private static Specification<ExpenseEntity> onOrBefore(LocalDate to) {
        return (root, query, builder) -> builder.lessThanOrEqualTo(root.get("date"), to);
    }

    private static Specification<ExpenseEntity> inCategory(UUID categoryId) {
        return (root, query, builder) -> builder.equal(root.get("category").get("id"), categoryId);
    }
}
