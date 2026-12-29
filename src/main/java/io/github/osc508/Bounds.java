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
