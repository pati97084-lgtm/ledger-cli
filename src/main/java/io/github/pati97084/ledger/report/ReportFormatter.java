package io.github.pati97084.ledger.report;

import java.util.Locale;

/**
 * Renders a {@link MonthlyReport} for output.
 */
public interface ReportFormatter {

    String format(MonthlyReport report);

    static ReportFormatter forName(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "text" -> new TextReportFormatter();
            case "csv" -> new CsvReportFormatter();
            default -> throw new IllegalArgumentException("Unknown format '" + name + "' (expected text or csv)");
        };
    }
}
