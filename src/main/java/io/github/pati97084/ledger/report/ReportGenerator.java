package io.github.pati97084.ledger.report;

import io.github.pati97084.ledger.model.Transaction;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Builds {@link MonthlyReport}s from categorized transactions.
 */
public final class ReportGenerator {

    private static final int DEFAULT_LARGEST_EXPENSES = 5;

    private final int largestExpenseCount;

    public ReportGenerator() {
        this(DEFAULT_LARGEST_EXPENSES);
    }

    public ReportGenerator(int largestExpenseCount) {
        if (largestExpenseCount < 0) {
            throw new IllegalArgumentException("largestExpenseCount must not be negative");
        }
        this.largestExpenseCount = largestExpenseCount;
    }

    public MonthlyReport monthly(List<Transaction> transactions, YearMonth month) {
        List<Transaction> inMonth = transactions.stream()
                .filter(t -> t.month().equals(month))
                .toList();
        List<Transaction> expenses = inMonth.stream().filter(Transaction::isExpense).toList();

        BigDecimal totalIncome = sum(inMonth.stream().filter(Transaction::isIncome).map(Transaction::amount));
        BigDecimal totalExpenses = sum(expenses.stream().map(t -> t.amount().negate()));

        Map<String, List<Transaction>> byCategory = expenses.stream()
                .collect(Collectors.groupingBy(Transaction::category));
        List<CategoryTotal> categoryTotals = byCategory.entrySet().stream()
                .map(entry -> new CategoryTotal(
                        entry.getKey(),
                        sum(entry.getValue().stream().map(t -> t.amount().negate())),
                        entry.getValue().size()))
                .sorted(Comparator.comparing(CategoryTotal::amount).reversed()
                        .thenComparing(CategoryTotal::category))
                .toList();

        List<Transaction> largest = expenses.stream()
                .sorted(Comparator.comparing(Transaction::amount).thenComparing(Transaction::date))
                .limit(largestExpenseCount)
                .toList();

        return new MonthlyReport(month, inMonth.size(), totalIncome, totalExpenses, categoryTotals, largest);
    }

    /** All months that contain at least one transaction, oldest first. */
    public static List<YearMonth> months(List<Transaction> transactions) {
        return transactions.stream().map(Transaction::month).distinct().sorted().toList();
    }

    public static Optional<YearMonth> latestMonth(List<Transaction> transactions) {
        return transactions.stream().map(Transaction::month).max(Comparator.naturalOrder());
    }

    private static BigDecimal sum(Stream<BigDecimal> amounts) {
        return amounts.reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
