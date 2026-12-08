package io.github.pati97084.ledger.rules;

import io.github.pati97084.ledger.model.Transaction;
import java.util.List;

/**
 * Applies an ordered list of {@link CategoryRule}s to transactions. The first
 * matching rule wins, so more specific rules should come first.
 */
public final class Categorizer {

    private final List<CategoryRule> rules;

    public Categorizer(List<CategoryRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public Transaction categorize(Transaction transaction) {
        for (CategoryRule rule : rules) {
            if (rule.matches(transaction.description())) {
                return transaction.withCategory(rule.category());
            }
        }
        return transaction.withCategory(Transaction.UNCATEGORIZED);
    }

    public List<Transaction> categorizeAll(List<Transaction> transactions) {
        return transactions.stream().map(this::categorize).toList();
    }

    public int ruleCount() {
        return rules.size();
    }
}
