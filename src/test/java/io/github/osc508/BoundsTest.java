package io.github.osc508;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BoundsTest {
    @ParameterizedTest
    @CsvSource({
        "12, 6, 3, 1, 12, 6, 3, 1",
        "-5, -5, 80, 24, 10, 5, 20, 10",
        "5, 14, 10, 4, 10, 14, 5, 1",
        "25, 3, 10, 4, 25, 5, 5, 2",
        "12, 6, 2147483647, 1, 12, 6, 18, 1",
    })
    void clip(int col, int row, int cols, int rows, int left, int top, int width, int height) {
        Bounds pane = new Bounds(10, 5, 20, 10);
        Bounds bounds = new Bounds(col, row, cols, rows);
        assertEquals(new Bounds(left, top, width, height), bounds.clip(pane));
        assertEquals(new Bounds(left, top, width, height), pane.clip(bounds));
    }

    @ParameterizedTest
    @CsvSource({"30, 5, 5, 1", "10, 0, 5, 5", "12, 6, 0, 1", "12, 6, 3, -1"})
    void clipToNothing(int col, int row, int cols, int rows) {
        Bounds pane = new Bounds(10, 5, 20, 10);
        Bounds bounds = new Bounds(col, row, cols, rows);
        assertNull(bounds.clip(pane));
        assertNull(pane.clip(bounds));
    }

    @ParameterizedTest
    @CsvSource({
        "10, 3, 20, 1, 2, 3, 28, 1",
        "-1, 5, 4, 2, -1, 3, 9, 4",
        "3, 3, 1, 1, 2, 3, 6, 1",
        "50, 50, 0, 1, 2, 3, 6, 1",
        "1, 3, 2147483647, 1, 1, 3, 2147483647, 1",
    })
    void union(int col, int row, int cols, int rows, int left, int top, int width, int height) {
        Bounds label = new Bounds(2, 3, 6, 1);
        Bounds other = new Bounds(col, row, cols, rows);
        assertEquals(new Bounds(left, top, width, height), label.union(other));
        assertEquals(new Bounds(left, top, width, height), other.union(label));
    }
}
