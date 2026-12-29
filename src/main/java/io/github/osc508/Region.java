package io.github.osc508;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** The part of the screen an inline program draws in (§7.5). */
public final class Region {
    private final int rows;
    private final @Nullable Integer cursor;

    /**
     * Creates a region with the cursor on its last row after a frame.
     *
     * @param rows how many rows it has
     */
    public Region(int rows) {
        this(rows, null);
    }

    /**
     * Creates a region.
     *
     * @param rows how many rows it has
     * @param cursor the region's row the cursor is on after a frame, from 0, or null for the last
     */
    public Region(int rows, @Nullable Integer cursor) {
        this.rows = rows;
        this.cursor = cursor;
    }

    /**
     * How many rows it has.
     *
     * @return the number of rows
     */
    public int rows() {
        return rows;
    }

    /**
     * The region's row the cursor is on after a frame, from 0.
     *
     * @return the row, or null for the last one
     */
    public @Nullable Integer cursor() {
        return cursor;
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof Region
                && rows == ((Region) other).rows
                && Objects.equals(cursor, ((Region) other).cursor);
    }

    @Override
    public int hashCode() {
        return Objects.hash(rows, cursor);
    }

    @Override
    public String toString() {
        return "Region[rows=" + rows + ", cursor=" + cursor + "]";
    }
}
