package io.github.osc508;

import java.util.Locale;

/** What an element is. Roles are ARIA's, so ARIA explains them (§7.6). */
public enum Role {
    GENERIC,
    GROUP,
    REGION,
    HEADING,
    PARAGRAPH,
    TEXT,
    SEPARATOR,
    TOOLBAR,
    DOCUMENT,
    LOG,
    STATUS,
    ALERT,
    TIMER,
    FIGURE,
    IMAGE,
    NOTE,
    CODE,
    TERMINAL,

    BUTTON,
    LINK,
    CHECKBOX,
    RADIO,
    RADIO_GROUP,
    SWITCH,
    TEXTBOX,
    SEARCHBOX,
    COMBOBOX,
    SLIDER,
    SPIN_BUTTON,
    PROGRESS_BAR,
    METER,
    SCROLLBAR,

    LIST,
    LIST_ITEM,
    LISTBOX,
    OPTION,
    MENU,
    MENU_BAR,
    MENU_ITEM,
    MENU_ITEM_CHECKBOX,
    MENU_ITEM_RADIO,
    TAB_LIST,
    TAB,
    TAB_PANEL,
    TREE,
    TREE_ITEM,
    TABLE,
    GRID,
    ROW,
    ROW_GROUP,
    CELL,
    GRID_CELL,
    COLUMN_HEADER,
    ROW_HEADER,

    DIALOG,
    ALERT_DIALOG,
    TOOLTIP;

    /** What the protocol calls it, which has nothing between words, such as {@code menuitem}. */
    final String wire = name().replace("_", "").toLowerCase(Locale.ROOT);
}
