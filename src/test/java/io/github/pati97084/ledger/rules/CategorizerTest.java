package io.github.pati97084.ledger.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.pati97084.ledger.model.Transaction;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class CategorizerTest {

    private static Transaction tx(String description) {
        return new Transaction(LocalDate.of(2026, 11, 1), description, new BigDecimal("-10.00"));
    }

    @Test
    void firstMatchingRuleWins() {
        Categorizer categorizer = new Categorizer(List.of(
                CategoryRule.keyword("Coffee", "starbucks"),
                CategoryRule.regex("Dining", "starbucks|chipotle")));

        assertEquals("Coffee", categorizer.categorize(tx("STARBUCKS STORE 1123")).category());
        assertEquals("Dining", categorizer.categorize(tx("CHIPOTLE 0442")).category());
    }

    @Test
    void unmatchedTransactionsAreUncategorized() {
        Categorizer categorizer = new Categorizer(List.of(CategoryRule.keyword("Fuel", "shell")));

        Transaction result = categorizer.categorize(tx("Some random shop").withCategory("Old"));

        assertEquals(Transaction.UNCATEGORIZED, result.category());
    }

    @Test
    void categorizeAllKeepsOrder() {
        Categorizer categorizer = new Categorizer(List.of(CategoryRule.keyword("Fuel", "shell")));

        List<Transaction> result = categorizer.categorizeAll(List.of(tx("Shell Oil"), tx("Bookstore")));

        assertEquals("Fuel", result.get(0).category());
        assertEquals(Transaction.UNCATEGORIZED, result.get(1).category());
    }
}
