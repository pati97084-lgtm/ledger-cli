package io.github.pati97084.ledger.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.pati97084.ledger.model.Transaction;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReportGeneratorTest {

    private static final YearMonth NOVEMBER = YearMonth.of(2026, 11);

    private static Transaction tx(String date, String description, String amount, String category) {
        return new Transaction(LocalDate.parse(date), description, new BigDecimal(amount), category);
    }

    private final List<Transaction> transactions = List.of(
            tx("2026-10-30", "October rent", "-1850.00", "Housing"),
            tx("2026-11-01", "November rent", "-1850.00", "Housing"),
            tx("2026-11-03", "Trader Joe's", "-54.12", "Groceries"),
            tx("2026-11-10", "Whole Foods", "-88.40", "Groceries"),
            tx("2026-11-12", "Chipotle", "-14.25", "Dining"),
            tx("2026-11-15", "Payroll", "3250.00", "Income"),
            tx("2026-11-30", "Payroll", "3250.00", "Income"));

    @Test
    void totalsIncomeExpensesAndNetForTheMonthOnly() {
        MonthlyReport report = new ReportGenerator().monthly(transactions, NOVEMBER);

        assertEquals(6, report.transactionCount());
        assertEquals(new BigDecimal("6500.00"), report.income());
        assertEquals(new BigDecimal("2006.77"), report.expenses());
        assertEquals(new BigDecimal("4493.23"), report.net());
        assertEquals(new BigDecimal("69.1"), report.savingsRatePercent().orElseThrow());
    }

    @Test
    void groupsExpensesByCategoryLargestFirst() {
        MonthlyReport report = new ReportGenerator().monthly(transactions, NOVEMBER);

        List<CategoryTotal> totals = report.expensesByCategory();
        assertEquals(List.of("Housing", "Groceries", "Dining"),
                totals.stream().map(CategoryTotal::category).toList());
        assertEquals(new BigDecimal("142.52"), totals.get(1).amount());
        assertEquals(2, totals.get(1).transactionCount());
        assertEquals(new BigDecimal("92.2"), report.shareOfExpenses(totals.get(0)));
    }

    @Test
    void listsLargestExpensesUpToTheLimit() {
        MonthlyReport report = new ReportGenerator(2).monthly(transactions, NOVEMBER);

        assertEquals(2, report.largestExpenses().size());
        assertEquals("November rent", report.largestExpenses().get(0).description());
        assertEquals("Whole Foods", report.largestExpenses().get(1).description());
    }

    @Test
    void emptyMonthProducesZeroTotals() {
        MonthlyReport report = new ReportGenerator().monthly(transactions, YearMonth.of(2026, 1));

        assertEquals(0, report.transactionCount());
        assertEquals(new BigDecimal("0.00"), report.expenses());
        assertTrue(report.savingsRatePercent().isEmpty());
        assertTrue(report.expensesByCategory().isEmpty());
    }

    @Test
    void findsMonthsPresentInTheData() {
        assertEquals(List.of(YearMonth.of(2026, 10), NOVEMBER), ReportGenerator.months(transactions));
        assertEquals(NOVEMBER, ReportGenerator.latestMonth(transactions).orElseThrow());
    }

    @Test
    void textFormatterIncludesSummaryAndBreakdown() {
        MonthlyReport report = new ReportGenerator().monthly(transactions, NOVEMBER);

        String text = new TextReportFormatter().format(report);

        assertTrue(text.startsWith("Spending report: November 2026"));
        assertTrue(text.contains("$6,500.00"));
        assertTrue(text.contains("Savings rate:   69.1%"));
        assertTrue(text.contains("Housing"));
        assertTrue(text.contains("Largest expenses"));
    }

    @Test
    void csvFormatterWritesOneRowPerCategory() {
        MonthlyReport report = new ReportGenerator().monthly(transactions, NOVEMBER);

        String[] lines = new CsvReportFormatter().format(report).split("\n");

        assertEquals(4, lines.length);
        assertEquals(CsvReportFormatter.HEADER, lines[0]);
        assertEquals("2026-11,Housing,1850.00,1,92.2", lines[1]);
    }

    @Test
    void negativeAmountsAreFormattedWithLeadingMinus() {
        assertEquals("-$1,234.50", TextReportFormatter.money(new BigDecimal("-1234.5")));
    }
}
