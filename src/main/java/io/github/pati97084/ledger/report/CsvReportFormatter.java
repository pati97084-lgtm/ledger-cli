package io.github.pati97084.ledger.report;

import io.github.pati97084.ledger.io.CsvWriter;
import java.util.List;

/**
 * Category breakdown as CSV, for spreadsheets or further processing.
 */
public final class CsvReportFormatter implements ReportFormatter {

    static final String HEADER = "month,category,amount,transactions,share_percent";

    @Override
    public String format(MonthlyReport report) {
        StringBuilder out = new StringBuilder(HEADER).append('\n');
        for (CategoryTotal total : report.expensesByCategory()) {
            out.append(CsvWriter.row(List.of(
                    report.month().toString(),
                    total.category(),
                    total.amount().toPlainString(),
                    Integer.toString(total.transactionCount()),
                    report.shareOfExpenses(total).toPlainString())))
                    .append('\n');
        }
        return out.toString();
    }
}
