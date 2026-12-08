package io.github.pati97084.ledger.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;

/**
 * A single bank transaction.
 *
 * <p>Amounts follow the usual bank convention: money coming in is positive,
 * money going out is negative. Amounts are always stored with two decimal places.
 */
public record Transaction(LocalDate date, String description, BigDecimal amount, String category) {

    public static final String UNCATEGORIZED = "Uncategorized";

    public Transaction {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(amount, "amount");
        description = description == null ? "" : description.strip();
        amount = amount.setScale(2, RoundingMode.HALF_UP);
        category = category == null || category.isBlank() ? UNCATEGORIZED : category.strip();
    }

    public Transaction(LocalDate date, String description, BigDecimal amount) {
        this(date, description, amount, null);
    }

    public Transaction withCategory(String newCategory) {
        return new Transaction(date, description, amount, newCategory);
    }

    public boolean isExpense() {
        return amount.signum() < 0;
    }

    public boolean isIncome() {
        return amount.signum() > 0;
    }

    public YearMonth month() {
        return YearMonth.from(date);
    }
}
