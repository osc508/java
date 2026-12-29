package io.github.osc508;

/** The rules on text (§12.1), and offsets into it (§7.8). */
final class Text {
    private static final String ELLIPSIS = "…";
    private static final int ELLIPSIS_BYTES = 3;

    private Text() {}

    /**
     * Replaces each control character with a space, so offsets into the text still hold, and cuts
     * the text to a number of bytes without splitting a character. Half a surrogate pair isn't a
     * character, so it's replaced too.
     */
    static String clean(String text, int limit, boolean lines) {
        StringBuilder changed = null;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            char replacement;
            if (isPair(text, i)) {
                i++;
                continue;
            } else if (Character.isSurrogate(c)) {
                replacement = '\ufffd';
            } else if (isControl(c, lines)) {
                replacement = ' ';
            } else {
                continue;
            }
            if (changed == null) changed = new StringBuilder(text);
            changed.setCharAt(i, replacement);
        }
        String clean = changed == null ? text : changed.toString();
        // No UTF-16 unit takes more than 3 bytes.
        if (clean.length() * 3L <= limit || bytes(clean) <= limit) return clean;
        int room = limit - ELLIPSIS_BYTES;
        int end = 0;
        while (end < clean.length()) {
            int character = clean.codePointAt(end);
            room -= bytes(character);
            if (room < 0) break;
            end += Character.charCount(character);
        }
        return clean.substring(0, end) + ELLIPSIS;
    }

    static String clean(String text, int limit) {
        return clean(text, limit, false);
    }

    /** How long clean text is in UTF-8. */
    static long bytes(String clean) {
        long bytes = 0;
        for (int at = 0; at < clean.length(); ) {
            int character = clean.codePointAt(at);
            bytes += bytes(character);
            at += Character.charCount(character);
        }
        return bytes;
    }

    private static int bytes(int character) {
        return character < 0x80 ? 1 : character < 0x800 ? 2 : character < 0x10000 ? 3 : 4;
    }

    /**
     * Text for the program to put in an element, without control characters that nobody could have
     * typed into it.
     */
    static String typed(String text, boolean lines) {
        StringBuilder typed = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            if (!isControl(text.charAt(i), lines)) typed.append(text.charAt(i));
        }
        return typed.toString();
    }

    private static boolean isControl(char c, boolean lines) {
        return Character.isISOControl(c) && !(lines && (c == '\n' || c == '\t'));
    }

    private static boolean isPair(String text, int at) {
        return at + 1 < text.length()
                && Character.isSurrogatePair(text.charAt(at), text.charAt(at + 1));
    }

    /** How many code points come before an index into a string. */
    static int codePoints(String text, int index) {
        int count = 0;
        for (int at = 0; at < Math.min(index, text.length()); count++)
            at += isPair(text, at) ? 2 : 1;
        return count;
    }

    /** The index into a string that has a number of code points before it. */
    static int index(String text, int codePoints) {
        int at = 0;
        for (int count = 0; count < codePoints && at < text.length(); count++) {
            at += isPair(text, at) ? 2 : 1;
        }
        return at;
    }
}
