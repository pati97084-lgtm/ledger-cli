package io.github.pati97084.ledger.report;

import io.github.pati97084.ledger.model.Transaction;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/**
 * Income and spending summary for a single month.
 *
 * @param expenses total money out, as a positive number
 * @param expensesByCategory spending per category, largest first
 * @param largestExpenses the biggest individual expenses, largest first
 */
public record MonthlyReport(
        YearMonth month,
        int transactionCount,
        BigDecimal income,
        BigDecimal expenses,
        List<CategoryTotal> expensesByCategory,
        List<Transaction> largestExpenses) {

    public MonthlyReport {
        expensesByCategory = List.copyOf(expensesByCategory);
        largestExpenses = List.copyOf(largestExpenses);
    }

    public BigDecimal net() {
        return income.subtract(expenses);
    }

    /** Share of income left over after expenses, in percent. Empty when there was no income. */
    public Optional<BigDecimal> savingsRatePercent() {
        if (income.signum() <= 0) {
            return Optional.empty();
        }
        return Optional.of(net().multiply(BigDecimal.valueOf(100)).divide(income, 1, RoundingMode.HALF_UP));
    }

    /** Share of total expenses taken by one category, in percent. */
    public BigDecimal shareOfExpenses(CategoryTotal total) {
        if (expenses.signum() == 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return total.amount().multiply(BigDecimal.valueOf(100)).divide(expenses, 1, RoundingMode.HALF_UP);
    }
}
