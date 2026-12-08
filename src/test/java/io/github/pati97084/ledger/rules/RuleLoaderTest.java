package io.github.pati97084.ledger.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import org.junit.jupiter.api.Test;

class RuleLoaderTest {

    private static List<CategoryRule> load(String text) throws IOException {
        return RuleLoader.load(new StringReader(text));
    }

    @Test
    void loadsKeywordAndRegexMatchersInFileOrder() throws IOException {
        List<CategoryRule> rules = load("""
                # comment
                Groceries = trader joe, whole foods

                Dining = /door ?dash|uber ?eats/, starbucks
                """);

        assertEquals(4, rules.size());
        assertEquals("Groceries", rules.get(0).category());
        assertTrue(rules.get(0).matches("TRADER JOE'S #552"));
        assertTrue(rules.get(2).matches("DOORDASH*CHIPOTLE"));
        assertTrue(rules.get(2).matches("Uber Eats order"));
        assertEquals("Dining", rules.get(3).category());
    }

    @Test
    void keywordsAreLiteralNotRegex() throws IOException {
        List<CategoryRule> rules = load("Fees = a.b\n");

        assertTrue(rules.get(0).matches("fee A.B charged"));
        assertFalse(rules.get(0).matches("axb"));
    }

    @Test
    void regexMayContainCommas() throws IOException {
        List<CategoryRule> rules = load("Transfers = /zelle\\s+(to|from),?\\s/, venmo\n");

        assertEquals(2, rules.size());
        assertTrue(rules.get(0).matches("ZELLE TO, J SMITH"));
        assertTrue(rules.get(1).matches("VENMO PAYMENT"));
    }

    @Test
    void reportsLineNumberForMalformedLine() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> load("Groceries = safeway\nthis line is wrong\n"));

        assertTrue(error.getMessage().startsWith("rules line 2"));
    }

    @Test
    void reportsInvalidRegex() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> load("Broken = /([a-z/\n"));

        assertTrue(error.getMessage().contains("invalid regular expression"));
    }
}
