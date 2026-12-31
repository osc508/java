package io.github.osc508;

import java.util.Locale;

/** What an element opens (§7.3). */
public enum Popup {
    /** A menu. */
    MENU,

    /** A list to choose from. */
    LISTBOX,

    /** A tree. */
    TREE,

    /** A grid. */
    GRID,

    /** A dialog. */
    DIALOG;

    final String wire = name().toLowerCase(Locale.ROOT);
}
