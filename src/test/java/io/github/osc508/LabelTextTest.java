package io.github.osc508;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class LabelTextTest {
    @Test
    void makesTextOneLine() {
        String[][] cases = {
            {"", ""},
            {"  a \n\t b  ", "a b"},
            {"\u001b[1;31mred\u001b[0m text", "red text"},
            {"\u001b]8;;https://example.com\u001b\\link\u001b]8;;\u0007", "link"},
            {"\u001b(Bx", "x"},
            {"\u001b]never ends", "never ends"},
            {"│ a ──── b │", "a b"},
            {"█████░░ 50%", "50%"},
            {"⠋ Loading ⠙⠥ x", "Loading ⠙⠥ x"},
            {"a\u00a0\u3000b\u0007c", "a b c"},
            {"● on ✓", "● on ✓"},
        };
        for (String[] each : cases) assertEquals(each[1], LabelText.oneLine(each[0]));
    }

    @Test
    void splitsLongText() {
        splits("");
        splits(" kept  ", " kept  ");
        splits(r("word ", 300), r("word ", 204) + "word", r("word ", 95));
        splits(r("a", 600) + "\n" + r("b b", 200), r("a", 600), r("b b", 200));
        splits("a\n" + r("bb ", 400), "a\n" + r("bb ", 340) + "bb", r("bb ", 59));
        splits("a" + r("\n", 2000), "a");
        splits(r("é", 1000), r("é", 512), r("é", 488));
        splits("x" + r("é", 600), "x" + r("é", 511), r("é", 89));
        splits(r("😀", 300), r("😀", 256), r("😀", 44));
    }

    @Test
    void countsCaretInCodePoints() {
        assertEquals(new Selection(2, 2), Selection.caret("a😀b", 3));
    }

    private static void splits(String text, String... parts) {
        assertEquals(Arrays.asList(parts), LabelText.split(text));
    }

    private static String r(String text, int count) {
        return String.join("", Collections.nCopies(count, text));
    }
}
