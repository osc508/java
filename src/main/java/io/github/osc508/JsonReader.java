package io.github.osc508;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Reads JSON, which Java has nothing for. Objects become maps, arrays lists, and numbers doubles.
 */
final class JsonReader {
    /** The terminal's messages have one level. More would only use up the stack. */
    private static final int MAX_DEPTH = 64;

    private static final Pattern NUMBER =
            Pattern.compile("-?(?:0|[1-9][0-9]*+)(?:\\.[0-9]++)?(?:[eE][+-]?[0-9]++)?");

    private final String text;
    private int at;

    private JsonReader(String text) {
        this.text = text;
    }

    /**
     * Reads a whole text.
     *
     * @throws IllegalArgumentException if it isn't JSON
     */
    static @Nullable Object read(String text) {
        JsonReader reader = new JsonReader(text);
        Object value = reader.value(0);
        if (reader.at < text.length()) throw reader.error();
        return value;
    }

    /** Reads a value and the white space around it. */
    private @Nullable Object value(int depth) {
        if (depth > MAX_DEPTH) throw error();
        skipSpace();
        Object value;
        switch (peek()) {
            case '{':
                value = object(depth);
                break;
            case '[':
                value = array(depth);
                break;
            case '"':
                value = string();
                break;
            case 't':
                value = word("true", true);
                break;
            case 'f':
                value = word("false", false);
                break;
            case 'n':
                value = word("null", null);
                break;
            default:
                value = number();
        }
        skipSpace();
        return value;
    }

    private Map<String, @Nullable Object> object(int depth) {
        Map<String, @Nullable Object> object = new HashMap<>();
        at++;
        skipSpace();
        if (take('}')) return object;
        do {
            skipSpace();
            if (peek() != '"') throw error();
            String name = string();
            skipSpace();
            if (!take(':')) throw error();
            object.put(name, value(depth + 1));
        } while (take(','));
        if (!take('}')) throw error();
        return object;
    }

    private List<@Nullable Object> array(int depth) {
        List<@Nullable Object> array = new ArrayList<>();
        at++;
        skipSpace();
        if (take(']')) return array;
        do {
            array.add(value(depth + 1));
        } while (take(','));
        if (!take(']')) throw error();
        return array;
    }

    private String string() {
        StringBuilder string = new StringBuilder();
        at++;
        while (true) {
            char c = next();
            if (c == '"') return string.toString();
            if (c < ' ') throw error();
            string.append(c == '\\' ? escaped() : c);
        }
    }

    private char escaped() {
        char c = next();
        switch (c) {
            case '"':
            case '\\':
            case '/':
                return c;
            case 'b':
                return '\b';
            case 'f':
                return '\f';
            case 'n':
                return '\n';
            case 'r':
                return '\r';
            case 't':
                return '\t';
            case 'u':
                int unit = 0;
                for (int i = 0; i < 4; i++) {
                    char digit = next();
                    // Character.digit takes digits from other scripts too.
                    int value = digit < 0x80 ? Character.digit(digit, 16) : -1;
                    if (value < 0) throw error();
                    unit = unit * 16 + value;
                }
                return (char) unit;
            default:
                throw error();
        }
    }

    private Double number() {
        Matcher matcher = NUMBER.matcher(text).region(at, text.length());
        if (!matcher.lookingAt()) throw error();
        at = matcher.end();
        return Double.valueOf(matcher.group());
    }

    private @Nullable Object word(String word, @Nullable Object value) {
        if (!text.startsWith(word, at)) throw error();
        at += word.length();
        return value;
    }

    private void skipSpace() {
        while (at < text.length() && " \t\r\n".indexOf(text.charAt(at)) >= 0) at++;
    }

    /** The next character, or 0 at the end, which isn't one that JSON can have. */
    private char peek() {
        return at < text.length() ? text.charAt(at) : 0;
    }

    private char next() {
        if (at >= text.length()) throw error();
        return text.charAt(at++);
    }

    private boolean take(char c) {
        if (peek() != c) return false;
        at++;
        return true;
    }

    private IllegalArgumentException error() {
        return new IllegalArgumentException("not JSON at " + at);
    }
}
