package io.github.pati97084.ledger.report;

import java.math.BigDecimal;

/**
 * Total spending for one category in a report period. {@code amount} is positive.
 */
public record CategoryTotal(String category, BigDecimal amount, int transactionCount) {
}
