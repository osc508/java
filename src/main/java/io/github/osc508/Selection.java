package io.github.osc508;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A caret, when both ends are equal, or a selection in an element's {@link Element#value() value}.
 *
 * <p>The protocol counts in code points. An index into a Java string counts UTF-16 units, which is
 * different after characters like emoji, so convert with {@link #fromIndexes} and {@link
 * #anchorIndex} or {@link #focusIndex}.
 */
public final class Selection {
    private final int anchor;
    private final int focus;

    /**
     * Creates one.
     *
     * @param anchor where the selection started, in code points
     * @param focus where the caret is, in code points
     */
    public Selection(int anchor, int focus) {
        this.anchor = anchor;
        this.focus = focus;
    }

    /**
     * Converts indexes into a Java string.
     *
     * @param value the element's text
     * @param anchor the index where the selection started
     * @param focus the index of the caret
     * @return the same selection in code points
     */
    public static Selection fromIndexes(String value, int anchor, int focus) {
        return new Selection(Text.codePoints(value, anchor), Text.codePoints(value, focus));
    }

    /**
     * Converts the index of a caret, with nothing selected, into a Java string.
     *
     * @param value the element's text
     * @param index the index of the caret
     * @return the caret in code points
     */
    public static Selection caret(String value, int index) {
        return fromIndexes(value, index, index);
    }

    /**
     * Converts where the selection started to an index into a Java string.
     *
     * @param value the element's text
     * @return the index
     */
    public int anchorIndex(String value) {
        return Text.index(value, anchor);
    }

    /**
     * Converts where the caret is to an index into a Java string.
     *
     * @param value the element's text
     * @return the index
     */
    public int focusIndex(String value) {
        return Text.index(value, focus);
    }

    /**
     * Where the selection started, in code points.
     *
     * @return where the selection started, in code points
     */
    public int anchor() {
        return anchor;
    }

    /**
     * Where the caret is, in code points.
     *
     * @return where the caret is, in code points
     */
    public int focus() {
        return focus;
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof Selection
                && anchor == ((Selection) other).anchor
                && focus == ((Selection) other).focus;
    }

    @Override
    public int hashCode() {
        return Objects.hash(anchor, focus);
    }

    @Override
    public String toString() {
        return "Selection[anchor=" + anchor + ", focus=" + focus + "]";
    }
}
