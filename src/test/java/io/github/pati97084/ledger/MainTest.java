package io.github.pati97084.ledger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MainTest {

    private Path workDir;
    private Path transactions;
    private Path rules;
    private final ByteArrayOutputStream stdout = new ByteArrayOutputStream();
    private final ByteArrayOutputStream stderr = new ByteArrayOutputStream();

    @BeforeEach
    void setUp() throws IOException {
        workDir = Files.createTempDirectory("ledger-test");
        transactions = Files.writeString(workDir.resolve("transactions.csv"), """
                Date,Description,Amount
                2026-10-28,SAFEWAY #1290,-61.03
                2026-11-01,OAKWOOD APTS RENT,-1850.00
                2026-11-03,TRADER JOE'S #552,-54.12
                2026-11-04,"STARBUCKS STORE 1123, SEATTLE",-6.45
                2026-11-15,ACME CORP PAYROLL,3250.00
                bad-date,Broken row,-1.00
                """);
        rules = Files.writeString(workDir.resolve("rules.txt"), """
                Housing = rent
                Groceries = safeway, trader joe
                Coffee = starbucks
                Income = payroll
                """);
    }

    @AfterEach
    void tearDown() throws IOException {
        try (Stream<Path> files = Files.walk(workDir)) {
            for (Path path : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    private int run(String... args) {
        Main main = new Main(
                new PrintStream(stdout, true, StandardCharsets.UTF_8),
                new PrintStream(stderr, true, StandardCharsets.UTF_8));
        return main.run(args);
    }

    private String out() {
        return stdout.toString(StandardCharsets.UTF_8);
    }

    private String err() {
        return stderr.toString(StandardCharsets.UTF_8);
    }

    @Test
    void reportDefaultsToLatestMonth() {
        int exit = run("report", transactions.toString(), "--rules", rules.toString());

        assertEquals(Main.EXIT_OK, exit);
        assertTrue(out().startsWith("Spending report: November 2026"));
        assertTrue(out().contains("Housing"));
        assertTrue(out().contains("Coffee"));
        assertTrue(err().contains("warning: skipped row 7"));
    }

    @Test
    void reportForExplicitMonthAsCsv() {
        int exit = run("report", transactions.toString(), "--rules=" + rules, "--month", "2026-10", "--format", "csv");

        assertEquals(Main.EXIT_OK, exit);
        assertEquals("month,category,amount,transactions,share_percent\n2026-10,Groceries,61.03,1,100.0\n", out());
    }

    @Test
    void categorizeQuotesDescriptionsContainingCommas() {
        int exit = run("categorize", transactions.toString(), "--rules", rules.toString());

        assertEquals(Main.EXIT_OK, exit);
        assertTrue(out().contains("2026-11-04,\"STARBUCKS STORE 1123, SEATTLE\",-6.45,Coffee"));
    }

    @Test
    void monthsListsCountsPerMonth() {
        int exit = run("months", transactions.toString());

        assertEquals(Main.EXIT_OK, exit);
        assertTrue(out().contains("2026-10  1 transactions"));
        assertTrue(out().contains("2026-11  4 transactions"));
    }

    @Test
    void missingFileIsAnError() {
        int exit = run("report", workDir.resolve("nope.csv").toString());

        assertEquals(Main.EXIT_ERROR, exit);
        assertTrue(err().contains("file not found"));
    }

    @Test
    void invalidMonthIsAnError() {
        int exit = run("report", transactions.toString(), "--month", "November");

        assertEquals(Main.EXIT_ERROR, exit);
        assertTrue(err().contains("expected YYYY-MM"));
    }

    @Test
    void unknownCommandAndOptionsPrintUsage() {
        assertEquals(Main.EXIT_USAGE, run("explode", transactions.toString()));
        assertEquals(Main.EXIT_USAGE, run("report", transactions.toString(), "--colour", "red"));
        assertEquals(Main.EXIT_USAGE, run());
        assertTrue(err().contains("Usage: ledger"));
    }

    @Test
    void helpPrintsUsageToStdout() {
        assertEquals(Main.EXIT_OK, run("--help"));
        assertTrue(out().contains("Commands:"));
    }
}
