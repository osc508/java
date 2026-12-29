package io.github.osc508;

import java.util.Locale;

/** How soon an announcement is spoken. */
public enum Priority {
    /** Once the screen reader has finished speaking. */
    POLITE,

    /** Right away. */
    ASSERTIVE;

    final String wire = name().toLowerCase(Locale.ROOT);
}
