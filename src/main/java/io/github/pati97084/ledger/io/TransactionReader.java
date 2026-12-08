package io.github.pati97084.ledger.io;

import io.github.pati97084.ledger.model.Transaction;
import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reads bank CSV exports into {@link Transaction}s.
 *
 * <p>Columns are located by header name, so the reader works with the column
 * layouts most banks use: either a single signed {@code Amount} column, or
 * separate {@code Debit}/{@code Credit} columns. Rows that cannot be read are
 * skipped and reported in the {@link ImportResult} instead of failing the import.
 */
public final class TransactionReader {

    private static final List<String> DATE_HEADERS =
            List.of("date", "transaction date", "posted date", "posting date", "booking date");
    private static final List<String> DESCRIPTION_HEADERS =
            List.of("description", "payee", "merchant", "memo", "details", "name");
    private static final List<String> AMOUNT_HEADERS = List.of("amount", "transaction amount");
    private static final List<String> DEBIT_HEADERS = List.of("debit", "withdrawal", "withdrawals", "money out");
    private static final List<String> CREDIT_HEADERS = List.of("credit", "deposit", "deposits", "money in");

    public static final List<DateTimeFormatter> DEFAULT_DATE_FORMATS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("M/d/uuuu"),
            DateTimeFormatter.ofPattern("M/d/uu"));

    private static final String BYTE_ORDER_MARK = String.valueOf((char) 0xFEFF);

    private final CsvParser parser;
    private final List<DateTimeFormatter> dateFormats;

    public TransactionReader() {
        this(new CsvParser(), DEFAULT_DATE_FORMATS);
    }

    public TransactionReader(CsvParser parser, List<DateTimeFormatter> dateFormats) {
        if (dateFormats.isEmpty()) {
            throw new IllegalArgumentException("At least one date format is required");
        }
        this.parser = parser;
        this.dateFormats = List.copyOf(dateFormats);
    }

    public ImportResult read(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return read(reader);
        }
    }

    public ImportResult read(Reader source) throws IOException {
        List<List<String>> rows = parser.parse(source);
        if (rows.isEmpty()) {
            return new ImportResult(List.of(), List.of());
        }

        Columns columns = Columns.fromHeader(rows.get(0));
        List<Transaction> transactions = new ArrayList<>();
        List<String> skipped = new ArrayList<>();

        for (int i = 1; i < rows.size(); i++) {
            try {
                transactions.add(toTransaction(rows.get(i), columns));
            } catch (IllegalArgumentException e) {
                skipped.add("row " + (i + 1) + ": " + e.getMessage());
            }
        }
        return new ImportResult(transactions, skipped);
    }

    private Transaction toTransaction(List<String> row, Columns columns) {
        LocalDate date = parseDate(requiredCell(row, columns.date(), "date"));
        String description = requiredCell(row, columns.description(), "description");

        BigDecimal amount;
        if (columns.amount() >= 0) {
            amount = parseAmount(requiredCell(row, columns.amount(), "amount"));
        } else {
            BigDecimal debit = optionalAmount(row, columns.debit());
            BigDecimal credit = optionalAmount(row, columns.credit());
            if (debit == null && credit == null) {
                throw new IllegalArgumentException("missing debit or credit amount");
            }
            amount = orZero(credit).abs().subtract(orZero(debit).abs());
        }
        return new Transaction(date, description, amount);
    }

    private LocalDate parseDate(String value) {
        for (DateTimeFormatter format : dateFormats) {
            try {
                return LocalDate.parse(value, format);
            } catch (DateTimeParseException ignored) {
                // try the next format
            }
        }
        throw new IllegalArgumentException("unrecognized date '" + value + "'");
    }

    /**
     * Parses amounts as banks tend to export them: {@code -12.50}, {@code $1,204.00},
     * {@code -$3.10} or accounting style {@code (45.00)} for negatives.
     */
    static BigDecimal parseAmount(String raw) {
        String value = raw.strip();
        boolean negative = false;
        if (value.startsWith("(") && value.endsWith(")")) {
            negative = true;
            value = value.substring(1, value.length() - 1);
        }
        value = value.replaceAll("[$€£,\\s]", "");
        try {
            BigDecimal amount = new BigDecimal(value);
            return negative ? amount.negate() : amount;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid amount '" + raw + "'");
        }
    }

    private static String requiredCell(List<String> row, int index, String name) {
        if (index >= row.size() || row.get(index).isBlank()) {
            throw new IllegalArgumentException("missing " + name);
        }
        return row.get(index).strip();
    }

    private static BigDecimal optionalAmount(List<String> row, int index) {
        if (index < 0 || index >= row.size() || row.get(index).isBlank()) {
            return null;
        }
        return parseAmount(row.get(index));
    }

    private static BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private record Columns(int date, int description, int amount, int debit, int credit) {

        static Columns fromHeader(List<String> header) {
            List<String> names = new ArrayList<>(header.size());
            for (String cell : header) {
                names.add(cell.replace(BYTE_ORDER_MARK, "").strip().toLowerCase(Locale.ROOT));
            }

            int date = indexOf(names, DATE_HEADERS);
            int description = indexOf(names, DESCRIPTION_HEADERS);
            int amount = indexOf(names, AMOUNT_HEADERS);
            int debit = indexOf(names, DEBIT_HEADERS);
            int credit = indexOf(names, CREDIT_HEADERS);

            if (date < 0) {
                throw missingColumn("date", DATE_HEADERS);
            }
            if (description < 0) {
                throw missingColumn("description", DESCRIPTION_HEADERS);
            }
            if (amount < 0 && debit < 0 && credit < 0) {
                throw new IllegalArgumentException(
                        "No amount column found; expected 'amount' or 'debit'/'credit' columns");
            }
            return new Columns(date, description, amount, debit, credit);
        }

        private static int indexOf(List<String> names, List<String> candidates) {
            for (String candidate : candidates) {
                int index = names.indexOf(candidate);
                if (index >= 0) {
                    return index;
                }
            }
            return -1;
        }

        private static IllegalArgumentException missingColumn(String column, List<String> candidates) {
            return new IllegalArgumentException(
                    "No " + column + " column found; expected one of " + candidates);
        }
    }
}
