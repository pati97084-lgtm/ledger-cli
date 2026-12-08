package io.github.pati97084.ledger.io;

import io.github.pati97084.ledger.model.Transaction;
import java.util.List;

/**
 * Outcome of importing a transaction file: the rows that were understood and a
 * human-readable note for every row that had to be skipped.
 */
public record ImportResult(List<Transaction> transactions, List<String> skippedRows) {

    public ImportResult {
        transactions = List.copyOf(transactions);
        skippedRows = List.copyOf(skippedRows);
    }

    public boolean hasSkippedRows() {
        return !skippedRows.isEmpty();
    }
}
