package io.github.pati97084.ledger.io;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/**
 * Small RFC 4180 style CSV parser.
 *
 * <p>Supports quoted fields, escaped quotes ({@code ""}), delimiters and line
 * breaks inside quoted fields, and both LF and CRLF line endings. Blank lines
 * are skipped. Every row is returned as an immutable list of raw strings;
 * interpreting the values is left to the caller.
 */
public final class CsvParser {

    private final char delimiter;

    public CsvParser() {
        this(',');
    }

    public CsvParser(char delimiter) {
        if (delimiter == '"' || delimiter == '\n' || delimiter == '\r') {
            throw new IllegalArgumentException("Unsupported delimiter: " + delimiter);
        }
        this.delimiter = delimiter;
    }

    public List<List<String>> parse(Reader source) throws IOException {
        BufferedReader reader = source instanceof BufferedReader buffered
                ? buffered
                : new BufferedReader(source);

        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        int line = 1;

        int c;
        while ((c = reader.read()) != -1) {
            char ch = (char) c;

            if (inQuotes) {
                if (ch == '"') {
                    reader.mark(1);
                    if (reader.read() == '"') {
                        field.append('"');
                    } else {
                        inQuotes = false;
                        reader.reset();
                    }
                } else {
                    if (ch == '\n') {
                        line++;
                    }
                    field.append(ch);
                }
                continue;
            }

            if (ch == '"') {
                if (!field.isEmpty()) {
                    throw new CsvFormatException("unexpected quote inside unquoted field", line);
                }
                inQuotes = true;
            } else if (ch == delimiter) {
                row.add(field.toString());
                field.setLength(0);
            } else if (ch == '\n') {
                row.add(field.toString());
                field.setLength(0);
                addRow(rows, row);
                row = new ArrayList<>();
                line++;
            } else if (ch != '\r') {
                field.append(ch);
            }
        }

        if (inQuotes) {
            throw new CsvFormatException("unterminated quoted field", line);
        }
        if (!field.isEmpty() || !row.isEmpty()) {
            row.add(field.toString());
            addRow(rows, row);
        }
        return rows;
    }

    private static void addRow(List<List<String>> rows, List<String> row) {
        boolean blankLine = row.size() == 1 && row.get(0).isBlank();
        if (!blankLine) {
            rows.add(List.copyOf(row));
        }
    }
}
