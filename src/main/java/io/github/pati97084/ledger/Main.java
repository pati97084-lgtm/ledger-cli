package io.github.pati97084.ledger;

import io.github.pati97084.ledger.io.CsvFormatException;
import io.github.pati97084.ledger.io.CsvParser;
import io.github.pati97084.ledger.io.CsvWriter;
import io.github.pati97084.ledger.io.ImportResult;
import io.github.pati97084.ledger.io.TransactionReader;
import io.github.pati97084.ledger.model.Transaction;
import io.github.pati97084.ledger.report.MonthlyReport;
import io.github.pati97084.ledger.report.ReportFormatter;
import io.github.pati97084.ledger.report.ReportGenerator;
import io.github.pati97084.ledger.rules.Categorizer;
import io.github.pati97084.ledger.rules.RuleLoader;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Command-line entry point.
 */
public final class Main {

    static final int EXIT_OK = 0;
    static final int EXIT_ERROR = 1;
    static final int EXIT_USAGE = 2;

    static final String USAGE = """
            Usage: ledger <command> <transactions.csv> [options]

            Commands:
              report       Summarize income and spending for one month
              categorize   Print every transaction with its category, as CSV
              months       List the months in the file with transaction counts

            Options:
              --rules <file>      Categorization rules (see samples/rules.txt)
              --month <YYYY-MM>   Month to report on (default: latest month in the file)
              --format <format>   Report format: text (default) or csv
              --delimiter <char>  Field delimiter of the input file (default: ',', use 'tab' for TSV)
              -h, --help          Show this help
            """;

    private final PrintStream out;
    private final PrintStream err;

    Main(PrintStream out, PrintStream err) {
        this.out = out;
        this.err = err;
    }

    public static void main(String[] args) {
        System.exit(new Main(System.out, System.err).run(args));
    }

    int run(String... args) {
        CommandLine commandLine;
        try {
            commandLine = CommandLine.parse(args);
        } catch (IllegalArgumentException e) {
            return usageError(e.getMessage());
        }

        if (commandLine.help()) {
            out.print(USAGE);
            return EXIT_OK;
        }
        if (commandLine.positional().size() != 2) {
            return usageError("expected a command and a transactions file");
        }

        String command = commandLine.positional().get(0);
        Path input = Path.of(commandLine.positional().get(1));

        try {
            return switch (command) {
                case "report" -> report(commandLine, input);
                case "categorize" -> categorize(commandLine, input);
                case "months" -> months(commandLine, input);
                default -> usageError("unknown command '" + command + "'");
            };
        } catch (NoSuchFileException e) {
            err.println("error: file not found: " + e.getFile());
            return EXIT_ERROR;
        } catch (IOException | IllegalArgumentException | CsvFormatException e) {
            err.println("error: " + e.getMessage());
            return EXIT_ERROR;
        }
    }

    private int report(CommandLine commandLine, Path input) throws IOException {
        List<Transaction> transactions = loadTransactions(commandLine, input);
        if (transactions.isEmpty()) {
            err.println("error: no transactions found in " + input);
            return EXIT_ERROR;
        }

        YearMonth month = commandLine.option("month")
                .map(Main::parseMonth)
                .orElseGet(() -> ReportGenerator.latestMonth(transactions).orElseThrow());
        ReportFormatter formatter = ReportFormatter.forName(commandLine.option("format").orElse("text"));

        MonthlyReport report = new ReportGenerator().monthly(transactions, month);
        out.print(formatter.format(report));
        return EXIT_OK;
    }

    private int categorize(CommandLine commandLine, Path input) throws IOException {
        List<Transaction> transactions = loadTransactions(commandLine, input);
        out.println("date,description,amount,category");
        for (Transaction t : transactions) {
            out.println(CsvWriter.row(List.of(
                    t.date().toString(), t.description(), t.amount().toPlainString(), t.category())));
        }
        return EXIT_OK;
    }

    private int months(CommandLine commandLine, Path input) throws IOException {
        Map<YearMonth, Integer> counts = new TreeMap<>();
        for (Transaction t : loadTransactions(commandLine, input)) {
            counts.merge(t.month(), 1, Integer::sum);
        }
        counts.forEach((month, count) -> out.printf("%s  %d transactions%n", month, count));
        return EXIT_OK;
    }

    private List<Transaction> loadTransactions(CommandLine commandLine, Path input) throws IOException {
        char delimiter = commandLine.option("delimiter").map(Main::parseDelimiter).orElse(',');
        TransactionReader reader = new TransactionReader(
                new CsvParser(delimiter), TransactionReader.DEFAULT_DATE_FORMATS);

        ImportResult result = reader.read(input);
        for (String skipped : result.skippedRows()) {
            err.println("warning: skipped " + skipped);
        }

        List<Transaction> transactions = result.transactions();
        if (commandLine.option("rules").isPresent()) {
            Path rulesFile = Path.of(commandLine.option("rules").get());
            transactions = new Categorizer(RuleLoader.load(rulesFile)).categorizeAll(transactions);
        }
        return transactions;
    }

    private static YearMonth parseMonth(String value) {
        try {
            return YearMonth.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("invalid --month '" + value + "', expected YYYY-MM");
        }
    }

    private static char parseDelimiter(String value) {
        if (value.equalsIgnoreCase("tab") || value.equals("\\t")) {
            return '\t';
        }
        if (value.length() != 1) {
            throw new IllegalArgumentException("--delimiter must be a single character");
        }
        return value.charAt(0);
    }

    private int usageError(String message) {
        err.println("error: " + message);
        err.print(USAGE);
        return EXIT_USAGE;
    }
}
