package io.github.pati97084.ledger.rules;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Assigns {@code category} to any transaction whose description matches {@code pattern}.
 */
public record CategoryRule(String category, Pattern pattern) {

    public CategoryRule {
        Objects.requireNonNull(pattern, "pattern");
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Category must not be blank");
        }
        category = category.strip();
    }

    /** Case-insensitive "description contains keyword" rule. */
    public static CategoryRule keyword(String category, String keyword) {
        return new CategoryRule(category,
                Pattern.compile(Pattern.quote(keyword.strip()), Pattern.CASE_INSENSITIVE));
    }

    /** Case-insensitive regular expression rule. */
    public static CategoryRule regex(String category, String regex) {
        return new CategoryRule(category, Pattern.compile(regex, Pattern.CASE_INSENSITIVE));
    }

    public boolean matches(String description) {
        return description != null && pattern.matcher(description).find();
    }
}
