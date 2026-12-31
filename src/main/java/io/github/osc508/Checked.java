package io.github.osc508;

import java.util.Locale;

/** Whether something is checked. */
public enum Checked {
    /** It isn't checked, but can be. */
    FALSE,

    /** It's checked. */
    TRUE,

    /**
     * Some of what it stands for is checked. This is only for a {@code checkbox} or {@code
     * menuitemcheckbox} that stands for several others, when only some of them are checked (§7.3).
     * Terminals take it for false on a {@code radio}, {@code menuitemradio} or {@code switch}.
     */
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
