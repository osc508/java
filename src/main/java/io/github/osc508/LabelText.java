package io.github.osc508;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Gets text that a program shows ready for a label or an announcement. */
public final class LabelText {
    private static final Pattern ESCAPES =
            Pattern.compile(
                    "\u001b(?:\\[[0-?]*[ -/]*[@-~]"
                            + "|[\\]PX^_][^\u0007\u001b]*+(?:\u0007|\u001b\\\\)"
                            + "|[ -/]*[0-~])");

    private LabelText() {}

    /**
     * Makes text one line, for a label. It takes out what only means something to the eye: colors
     * and other escape sequences, box drawing and blocks, a braille pattern on its own, which is a
     * frame of a spinner, and the spaces and line breaks that line things up.
     *
     * @param text the text
     * @return the text as one line
     */
    public static String oneLine(String text) {
        String plain = text.indexOf('\u001b') < 0 ? text : ESCAPES.matcher(text).replaceAll("");
        StringBuilder line = new StringBuilder(plain.length());
        for (int at = 0; at < plain.length(); ) {
            int start = at;
            while (at < plain.length() && !isGap(plain.charAt(at))) at++;
            if (at > start && !(at == start + 1 && isBraille(plain.charAt(start)))) {
                if (line.length() > 0) line.append(' ');
                line.append(plain, start, at);
            }
            at++;
        }
        return line.toString();
    }

    private static boolean isGap(char c) {
        return Character.isSpaceChar(c)
                || Character.isISOControl(c)
                || (c >= '\u2500' && c <= '\u259f');
    }

    private static boolean isBraille(char c) {
        return c >= '\u2800' && c <= '\u28ff';
    }

    /**
     * Splits text into parts that each fit into one label or one announcement, which are cut off
     * otherwise. It splits at line ends or spaces if it can, and drops the spaces there.
     *
     * @param text the text
     * @return the parts, or none if the text is empty
     */
    public static List<String> split(String text) {
        List<String> parts = new ArrayList<>();
        int start = 0;
        while (start < text.length()) {
            // Where the part has to end, and how far a line end has to be to split there.
            int end = start;
            int half = -1;
            for (int bytes = 0; end < text.length(); ) {
                int character = text.codePointAt(end);
                if (half < 0 && bytes >= Wired.MAX_TEXT / 2) half = end;
                bytes += Text.bytes(character);
                if (bytes > Wired.MAX_TEXT) break;
                end += Character.charCount(character);
            }
            if (end == text.length()) {
                parts.add(text.substring(start));
                break;
            }
            int cut = end;
            if (!isSpace(text.charAt(end))) {
                int line = text.lastIndexOf('\n', end - 1);
                int space = end - 1;
                while (space >= start && !isSpace(text.charAt(space))) space--;
                if (line >= half) cut = line;
                else if (space >= start) cut = space;
            }
            int last = cut;
            while (last > start && isSpace(text.charAt(last - 1))) last--;
            if (last > start) parts.add(text.substring(start, last));
            start = cut;
            while (start < text.length() && isSpace(text.charAt(start))) start++;
        }
        return parts;
    }

    private static boolean isSpace(char c) {
        return c == ' ' || (c >= '\t' && c <= '\r');
    }
}
