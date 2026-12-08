package io.github.pati97084.ledger.rules;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.PatternSyntaxException;

/**
 * Loads categorization rules from a plain-text file.
 *
 * <pre>
 * # Lines starting with '#' are comments.
 * Groceries = trader joe, whole foods, safeway
 * Dining    = starbucks, /door ?dash|uber ?eats/
 * </pre>
 *
 * <p>Each line maps a category to a comma-separated list of matchers. A plain
 * matcher is a case-insensitive keyword; a matcher wrapped in slashes is a
 * case-insensitive regular expression. Rules keep the order of the file.
 */
public final class RuleLoader {

    private RuleLoader() {
    }

    public static List<CategoryRule> load(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return load(reader);
        }
    }

    public static List<CategoryRule> load(Reader source) throws IOException {
        List<CategoryRule> rules = new ArrayList<>();
        BufferedReader reader = new BufferedReader(source);
        String line;
        int lineNumber = 0;

        while ((line = reader.readLine()) != null) {
            lineNumber++;
            String trimmed = line.strip();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }

            int separator = trimmed.indexOf('=');
            if (separator <= 0) {
                throw error(lineNumber, "expected 'Category = matcher, matcher, ...'");
            }
            String category = trimmed.substring(0, separator).strip();
            String matchers = trimmed.substring(separator + 1).strip();
            if (category.isEmpty() || matchers.isEmpty()) {
                throw error(lineNumber, "category and at least one matcher are required");
            }

            for (String matcher : splitMatchers(matchers)) {
                rules.add(toRule(category, matcher, lineNumber));
            }
        }
        return rules;
    }

    private static CategoryRule toRule(String category, String matcher, int lineNumber) {
        boolean isRegex = matcher.length() > 2 && matcher.startsWith("/") && matcher.endsWith("/");
        if (!isRegex) {
            return CategoryRule.keyword(category, matcher);
        }
        try {
            return CategoryRule.regex(category, matcher.substring(1, matcher.length() - 1));
        } catch (PatternSyntaxException e) {
            throw error(lineNumber, "invalid regular expression " + matcher + ": " + e.getDescription());
        }
    }

    /**
     * Splits on commas, except for commas inside a /regex/ matcher.
     */
    private static List<String> splitMatchers(String matchers) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inRegex = false;

        for (int i = 0; i < matchers.length(); i++) {
            char ch = matchers.charAt(i);
            if (ch == '/' && (current.toString().isBlank() || inRegex)) {
                inRegex = !inRegex;
            }
            if (ch == ',' && !inRegex) {
                addMatcher(result, current);
            } else {
                current.append(ch);
            }
        }
        addMatcher(result, current);
        return result;
    }

    private static void addMatcher(List<String> result, StringBuilder current) {
        String matcher = current.toString().strip();
        if (!matcher.isEmpty()) {
            result.add(matcher);
        }
        current.setLength(0);
    }

    private static IllegalArgumentException error(int lineNumber, String message) {
        return new IllegalArgumentException("rules line " + lineNumber + ": " + message);
    }
}
