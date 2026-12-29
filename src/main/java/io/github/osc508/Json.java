package io.github.osc508;

import java.math.BigDecimal;
import java.util.Collection;
import org.jspecify.annotations.Nullable;

/** Writes one JSON object. */
final class Json {
    private final StringBuilder text = new StringBuilder("{");

    /** Adds a field that's JSON already, unless it's null. */
    Json raw(String name, @Nullable String json) {
        if (json == null) return this;
        if (text.length() > 1) text.append(',');
        text.append('"').append(name).append("\":").append(json);
        return this;
    }

    Json add(String name, @Nullable String value) {
        return raw(name, value == null ? null : quote(value));
    }

    /** Adds a whole number or a {@code boolean}, which JSON writes as Java does. */
    Json add(String name, @Nullable Object value) {
        return raw(name, value == null ? null : value.toString());
    }

    Json add(String name, @Nullable Double value) {
        return raw(name, value == null ? null : number(value));
    }

    /** Adds a field only if it's true. */
    Json flag(String name, boolean value) {
        return raw(name, value ? "true" : null);
    }

    /** Adds a field only if it has items. */
    Json list(String name, Collection<String> items) {
        return raw(name, items.isEmpty() ? null : "[" + String.join(",", items) + "]");
    }

    @Override
    public String toString() {
        return text + "}";
    }

    /** Text has been through {@link Text#clean}, which leaves few characters to escape. */
    static String quote(String clean) {
        StringBuilder quoted = new StringBuilder(clean.length() + 2).append('"');
        for (int i = 0; i < clean.length(); i++) {
            char c = clean.charAt(i);
            switch (c) {
                case '"':
                case '\\':
                    quoted.append('\\').append(c);
                    break;
                case '\n':
                    quoted.append("\\n");
                    break;
                case '\t':
                    quoted.append("\\t");
                    break;
                default:
                    quoted.append(c);
            }
        }
        return quoted.append('"').toString();
    }

    /** Writes 42 as {@code 42}, where Java writes {@code 42.0}, and big and small ones in full. */
    static String number(double number) {
        // -0 and 0 are the same to everyone who reads them.
        if (number == 0) return "0";
        double size = Math.abs(number);
        if (size < 1e-6 || size >= 1e21) return Double.toString(number);
        return new BigDecimal(Double.toString(number)).stripTrailingZeros().toPlainString();
    }
}
