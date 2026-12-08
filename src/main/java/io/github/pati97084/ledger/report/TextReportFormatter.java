package io.github.pati97084.ledger.report;

import io.github.pati97084.ledger.model.Transaction;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Human-readable report for the terminal.
 */
public final class TextReportFormatter implements ReportFormatter {

    private static final DateTimeFormatter MONTH_TITLE = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.US);
    private static final int BAR_WIDTH = 20;
    private static final int MAX_DESCRIPTION = 32;

    @Override
    public String format(MonthlyReport report) {
        StringBuilder out = new StringBuilder();
        String title = "Spending report: " + report.month().format(MONTH_TITLE);
        out.append(title).append('\n')
                .append("=".repeat(title.length())).append("\n\n");

        out.append(String.format("%-16s%d%n", "Transactions:", report.transactionCount()));
        out.append(String.format("%-16s%s%n", "Income:", money(report.income())));
        out.append(String.format("%-16s%s%n", "Expenses:", money(report.expenses())));
        out.append(String.format("%-16s%s%n", "Net:", money(report.net())));
        report.savingsRatePercent().ifPresent(rate ->
                out.append(String.format("%-16s%s%%%n", "Savings rate:", rate.toPlainString())));

        if (!report.expensesByCategory().isEmpty()) {
            int nameWidth = report.expensesByCategory().stream()
                    .mapToInt(total -> total.category().length())
                    .max()
                    .orElse(10);
            out.append("\nExpenses by category\n");
            for (CategoryTotal total : report.expensesByCategory()) {
                BigDecimal share = report.shareOfExpenses(total);
                out.append(String.format("  %-" + nameWidth + "s  %12s  %5s%%  %s%n",
                        total.category(),
                        money(total.amount()),
                        share.toPlainString(),
                        bar(share)));
            }
        }

        if (!report.largestExpenses().isEmpty()) {
            out.append("\nLargest expenses\n");
            for (Transaction t : report.largestExpenses()) {
                out.append(String.format("  %s  %-" + MAX_DESCRIPTION + "s  %12s%n",
                        t.date(),
                        truncate(t.description()),
                        money(t.amount().negate())));
            }
        }
        return out.toString();
    }

    static String money(BigDecimal amount) {
        DecimalFormat format = new DecimalFormat("$#,##0.00;-$#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        return format.format(amount);
    }

    private static String bar(BigDecimal sharePercent) {
        int length = sharePercent.multiply(BigDecimal.valueOf(BAR_WIDTH))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                .intValue();
        return "#".repeat(Math.max(length, sharePercent.signum() > 0 ? 1 : 0));
    }

    private static String truncate(String text) {
        return text.length() <= MAX_DESCRIPTION ? text : text.substring(0, MAX_DESCRIPTION - 3) + "...";
    }
}
