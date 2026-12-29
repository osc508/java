package io.github.osc508;

import java.util.Locale;

/** Whether a tree stands in for the terminal's text or adds to it (§11.3). */
public enum Presentation {
    /** It stands in for the text. */
    REPLACE,

    /** It adds to the text. */
    SUPPLEMENT;

    final String wire = name().toLowerCase(Locale.ROOT);
}
