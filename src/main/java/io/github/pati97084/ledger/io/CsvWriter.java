package io.github.pati97084.ledger.io;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Helpers for writing CSV output that round-trips through {@link CsvParser}.
 */
public final class CsvWriter {

    private CsvWriter() {
    }

    public static String row(List<String> values) {
        return values.stream().map(CsvWriter::escape).collect(Collectors.joining(","));
    }

    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.indexOf(',') >= 0
                || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return value;
        }
        return '"' + value.replace("\"", "\"\"") + '"';
    }
}
