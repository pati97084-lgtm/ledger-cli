package io.github.pati97084.ledger.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.pati97084.ledger.model.Transaction;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class TransactionReaderTest {

    private final TransactionReader reader = new TransactionReader();

    private ImportResult read(String csv) throws IOException {
        return reader.read(new StringReader(csv));
    }

    @Test
    void readsSignedAmountColumn() throws IOException {
        ImportResult result = read("""
                Date,Description,Amount
                2026-11-03,TRADER JOE'S #552,-54.12
                2026-11-15,ACME CORP PAYROLL,3250.00
                """);

        assertEquals(2, result.transactions().size());
        Transaction groceries = result.transactions().get(0);
        assertEquals(LocalDate.of(2026, 11, 3), groceries.date());
        assertEquals("TRADER JOE'S #552", groceries.description());
        assertEquals(new BigDecimal("-54.12"), groceries.amount());
        assertEquals(Transaction.UNCATEGORIZED, groceries.category());
        assertTrue(result.transactions().get(1).isIncome());
    }

    @Test
    void combinesDebitAndCreditColumns() throws IOException {
        ImportResult result = read("""
                Posted Date,Payee,Debit,Credit
                11/02/2026,Shell Oil,41.80,
                11/05/2026,Refund - Amazon,,19.99
                """);

        assertEquals(new BigDecimal("-41.80"), result.transactions().get(0).amount());
        assertEquals(new BigDecimal("19.99"), result.transactions().get(1).amount());
        assertEquals(LocalDate.of(2026, 11, 2), result.transactions().get(0).date());
    }

    @Test
    void understandsCurrencySymbolsThousandsAndParentheses() {
        assertEquals(new BigDecimal("1204.00"), TransactionReader.parseAmount("$1,204.00"));
        assertEquals(new BigDecimal("-3.10"), TransactionReader.parseAmount("-$3.10"));
        assertEquals(new BigDecimal("-45.00"), TransactionReader.parseAmount("(45.00)"));
    }

    @Test
    void skipsBadRowsAndReportsThem() throws IOException {
        ImportResult result = read("""
                Date,Description,Amount
                2026-11-01,Coffee,-4.50
                not-a-date,Mystery,-1.00
                2026-11-02,,-3.00
                2026-11-03,Lunch,abc
                """);

        assertEquals(1, result.transactions().size());
        assertEquals(3, result.skippedRows().size());
        assertTrue(result.skippedRows().get(0).startsWith("row 3:"));
        assertTrue(result.skippedRows().get(1).contains("missing description"));
        assertTrue(result.skippedRows().get(2).contains("invalid amount"));
    }

    @Test
    void ignoresByteOrderMarkAndHeaderCase() throws IOException {
        ImportResult result = read((char) 0xFEFF + "DATE,MEMO,AMOUNT\n2026-11-09,Netflix,-15.49\n");

        assertEquals(1, result.transactions().size());
        assertEquals("Netflix", result.transactions().get(0).description());
    }

    @Test
    void failsWhenRequiredColumnsAreMissing() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> read("Date,Amount\n2026-11-01,-4.50\n"));

        assertTrue(error.getMessage().contains("description"));
    }

    @Test
    void returnsEmptyResultForEmptyInput() throws IOException {
        ImportResult result = read("");

        assertTrue(result.transactions().isEmpty());
        assertTrue(result.skippedRows().isEmpty());
    }
}
