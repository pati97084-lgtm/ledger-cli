package io.github.pati97084.ledger.io;

/**
 * Thrown when CSV input is structurally invalid, for example an unterminated quote.
 */
public class CsvFormatException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int line;

    public CsvFormatException(String message, int line) {
        super("CSV line " + line + ": " + message);
        this.line = line;
    }

    public int line() {
        return line;
    }
}
