package io.github.pati97084.ledger.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import org.junit.jupiter.api.Test;

class CsvParserTest {

    private final CsvParser parser = new CsvParser();

    private List<List<String>> parse(String input) throws IOException {
        return parser.parse(new StringReader(input));
    }

    @Test
    void parsesSimpleRows() throws IOException {
        List<List<String>> rows = parse("a,b,c\n1,2,3\n");

        assertEquals(List.of(List.of("a", "b", "c"), List.of("1", "2", "3")), rows);
    }

    @Test
    void handlesQuotedFieldsWithDelimitersAndEscapedQuotes() throws IOException {
        List<List<String>> rows = parse("\"Smith, John\",\"He said \"\"hi\"\"\",x");

        assertEquals(List.of(List.of("Smith, John", "He said \"hi\"", "x")), rows);
    }

    @Test
    void keepsLineBreaksInsideQuotedFields() throws IOException {
        List<List<String>> rows = parse("note,\"line one\nline two\"\nnext,row");

        assertEquals(2, rows.size());
        assertEquals("line one\nline two", rows.get(0).get(1));
        assertEquals(List.of("next", "row"), rows.get(1));
    }

    @Test
    void supportsCrlfLineEndingsAndSkipsBlankLines() throws IOException {
        List<List<String>> rows = parse("a,b\r\n\r\n1,2\r\n");

        assertEquals(List.of(List.of("a", "b"), List.of("1", "2")), rows);
    }

    @Test
    void preservesEmptyFields() throws IOException {
        List<List<String>> rows = parse("a,,c,\n\"\",x,,");

        assertEquals(List.of("a", "", "c", ""), rows.get(0));
        assertEquals(List.of("", "x", "", ""), rows.get(1));
    }

    @Test
    void supportsCustomDelimiter() throws IOException {
        List<List<String>> rows = new CsvParser(';').parse(new StringReader("a;b,c;d"));

        assertEquals(List.of(List.of("a", "b,c", "d")), rows);
    }

    @Test
    void rejectsUnterminatedQuote() {
        CsvFormatException error = assertThrows(CsvFormatException.class, () -> parse("a,\"oops\nb,c"));

        assertEquals(2, error.line());
    }

    @Test
    void rejectsQuoteInsideUnquotedField() {
        assertThrows(CsvFormatException.class, () -> parse("ab\"c,d"));
    }

    @Test
    void writerOutputRoundTrips() throws IOException {
        List<String> values = List.of("plain", "with,comma", "with \"quotes\"", "multi\nline");

        List<List<String>> rows = parse(CsvWriter.row(values));

        assertEquals(List.of(values), rows);
    }
}
