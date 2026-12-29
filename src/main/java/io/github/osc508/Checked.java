package io.github.osc508;

import java.util.Locale;

/** Whether something is checked. */
public enum Checked {
    /** It isn't checked, but can be. */
    FALSE,

    /** It's checked. */
    TRUE,

    /** Some of what it stands for is checked. */
    MIXED;

    final String wire = name().toLowerCase(Locale.ROOT);

    /**
     * Converts a {@code boolean}.
     *
     * @param checked whether it's checked
     * @return {@link #TRUE} or {@link #FALSE}
     */
    public static Checked of(boolean checked) {
        return checked ? TRUE : FALSE;
    }
}
