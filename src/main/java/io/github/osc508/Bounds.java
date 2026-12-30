package io.github.osc508;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A rectangle of cells, relative to the program's region: the whole screen for a fullscreen
 * program. Terminals use it to show what a screen reader is reading, so give it to the focused
 * element and to those that take actions.
 */
public final class Bounds {
    private final int col;
    private final int row;
    private final int cols;
    private final int rows;

    /**
     * Creates one.
     *
     * @param col the leftmost column, from 0
     * @param row the top row, from 0
     * @param cols the width
     * @param rows the height
     */
    public Bounds(int col, int row, int cols, int rows) {
        this.col = col;
        this.row = row;
        this.cols = cols;
        this.rows = rows;
    }

    /**
     * The leftmost column, from 0.
     *
     * @return the leftmost column, from 0
     */
    public int col() {
        return col;
    }

    /**
     * The top row, from 0.
     *
     * @return the top row, from 0
     */
    public int row() {
        return row;
    }

    /**
     * The width.
     *
     * @return the width
     */
    public int cols() {
        return cols;
    }

    /**
     * The height.
     *
     * @return the height
     */
    public int rows() {
        return rows;
    }

    /**
     * The part that's inside another rectangle, such as the screen or the pane that the element is
     * in.
     *
     * @param to the rectangle to stay inside
     * @return the part inside it, or null if no cell is
     */
    public @Nullable Bounds clip(Bounds to) {
        int left = Math.max(col, to.col);
        int top = Math.max(row, to.row);
        long width = Math.min((long) col + cols, (long) to.col + to.cols) - left;
        long height = Math.min((long) row + rows, (long) to.row + to.rows) - top;
        return width > 0 && height > 0 ? new Bounds(left, top, (int) width, (int) height) : null;
    }

    /**
     * The smallest rectangle around both, such as for a label and the field next to it. One without
     * cells doesn't count.
     *
     * @param other the other rectangle
     * @return the rectangle around both
     */
    public Bounds union(Bounds other) {
        if (!other.hasCells()) {
            return this;
        }
        if (!hasCells()) {
            return other;
        }
        int left = Math.min(col, other.col);
        int top = Math.min(row, other.row);
        long width = Math.max((long) col + cols, (long) other.col + other.cols) - left;
        long height = Math.max((long) row + rows, (long) other.row + other.rows) - top;
        return new Bounds(
                left,
                top,
                (int) Math.min(width, Integer.MAX_VALUE),
                (int) Math.min(height, Integer.MAX_VALUE));
    }

    private boolean hasCells() {
        return cols > 0 && rows > 0;
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof Bounds
                && col == ((Bounds) other).col
                && row == ((Bounds) other).row
                && cols == ((Bounds) other).cols
                && rows == ((Bounds) other).rows;
    }

    @Override
    public int hashCode() {
        return Objects.hash(col, row, cols, rows);
    }

    @Override
    public String toString() {
        return "Bounds[col=" + col + ", row=" + row + ", cols=" + cols + ", rows=" + rows + "]";
    }
}
