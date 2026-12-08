# ledger-cli

[![CI](https://github.com/pati97084-lgtm/ledger-cli/actions/workflows/ci.yml/badge.svg)](https://github.com/pati97084-lgtm/ledger-cli/actions/workflows/ci.yml)

A small command-line tool for personal finance. It imports the CSV export from
your bank, sorts every transaction into a category using simple rules, and
prints a monthly summary of where the money went.

```
$ ledger report samples/transactions.csv --rules samples/rules.txt

Spending report: November 2026
==============================

Transactions:   18
Income:         $6,519.99
Expenses:       $2,753.04
Net:            $3,766.95
Savings rate:   57.8%

Expenses by category
  Housing           $1,850.00   67.2%  #############
  Groceries           $209.83    7.6%  ##
  Transfers           $200.00    7.3%  #
  Utilities           $174.18    6.3%  #
  Shopping            $129.99    4.7%  #
  ...
```

## Features

- Reads CSV exports from most banks: columns are found by header name, with
  either one signed `Amount` column or separate `Debit`/`Credit` columns.
- Understands `$1,204.00`, `-$3.10` and accounting-style `(45.00)` amounts,
  ISO and US date formats, quoted fields, CRLF line endings and a UTF-8 BOM.
- Rows it can't read are skipped with a warning instead of failing the import.
- Rule-based categorization with keywords and regular expressions.
- Text report for the terminal, or CSV for spreadsheets.
- No runtime dependencies: just Java 21.

## Requirements

- Java 21 or newer
- Maven 3.9+ to build

## Build

```bash
mvn package
```

This runs the tests and produces `target/ledger.jar`.

## Usage

```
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
```

Examples:

```bash
# Report for the latest month in the file
java -jar target/ledger.jar report samples/transactions.csv --rules samples/rules.txt

# Report for October as CSV
java -jar target/ledger.jar report samples/transactions.csv --rules samples/rules.txt \
    --month 2026-10 --format csv > october.csv

# Check how each transaction was categorized
java -jar target/ledger.jar categorize samples/transactions.csv --rules samples/rules.txt
```

Exit codes: `0` success, `1` error (unreadable file, bad rules, ...), `2` invalid usage.

## Categorization rules

Rules live in a plain-text file, one category per line:

```
# Category = matcher, matcher, /regular expression/
Income    = payroll, /refund/
Groceries = trader joe, safeway, whole foods
Dining    = chipotle, /door ?dash|uber ?eats/
```

- Plain matchers are case-insensitive keywords matched anywhere in the description.
- Matchers wrapped in `/.../` are case-insensitive regular expressions.
- Rules are checked from top to bottom and the first match wins.
- Anything that matches no rule is reported as `Uncategorized`.

A complete example is in [`samples/rules.txt`](samples/rules.txt).

## Input format

The first row must be a header. Recognized column names (case-insensitive):

| Field       | Header names                                                    |
|-------------|-----------------------------------------------------------------|
| Date        | `date`, `transaction date`, `posted date`, `posting date`, `booking date` |
| Description | `description`, `payee`, `merchant`, `memo`, `details`, `name`   |
| Amount      | `amount`, `transaction amount`                                  |
| Debit       | `debit`, `withdrawal`, `withdrawals`, `money out`               |
| Credit      | `credit`, `deposit`, `deposits`, `money in`                     |

Money coming in is positive and money going out is negative. With separate
debit and credit columns, the amount is `credit - debit`.

## Project layout

```
src/main/java/io/github/pati97084/ledger/
├── Main.java, CommandLine.java   CLI entry point and argument parsing
├── io/                           CSV parsing/writing and transaction import
├── model/                        Transaction record
├── rules/                        Rule loading and categorization
└── report/                       Monthly report and output formats
```

## License

[MIT](LICENSE)
