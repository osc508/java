package io.github.osc508;

import java.util.Locale;

/** Which way an element runs (§7.3). */
public enum Orientation {
    /** From side to side. */
    HORIZONTAL,

    /** Up and down. */
    VERTICAL;

    final String wire = name().toLowerCase(Locale.ROOT);
}
