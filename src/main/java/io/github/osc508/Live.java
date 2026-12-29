package io.github.osc508;

import java.util.Locale;

/** How changes to an element are announced (§7.4). */
public enum Live {
    /** They aren't. */
    OFF,

    /** Once the screen reader has finished speaking. */
    POLITE,

    /** Right away. */
    ASSERTIVE;

    final String wire = name().toLowerCase(Locale.ROOT);
}
