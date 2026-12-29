package io.github.osc508;

import java.util.Locale;

/** Something that can be done to an element (§9.1). */
public enum ActionName {
    // Terminals send the first twelve as numbers, in this order from 1.

    /** Do what the element is for, such as pressing a button. */
    CLICK,

    /** Move the user's attention to the element. */
    FOCUS,

    /** Open the element. */
    EXPAND,

    /** Close the element. */
    COLLAPSE,

    /** Raise the element's number by a step. */
    INCREMENT,

    /** Lower the element's number by a step. */
    DECREMENT,

    /** Scroll until the element is on screen. */
    SCROLL_INTO_VIEW,

    /** Scroll the element's content up. */
    SCROLL_UP,

    /** Scroll the element's content down. */
    SCROLL_DOWN,

    /** Open the element's context menu. */
    SHOW_CONTEXT_MENU,

    /** Close the element, such as a dialog. */
    DISMISS,

    /**
     * One of the element's {@link Element#customActions(CustomAction...) custom actions}. List it
     * there, not in {@link Element#actions(ActionName...)}.
     */
    CUSTOM,

    /** Change the element's text or number. */
    SET_VALUE,

    /** Move the caret or the selection in the element's text. */
    SET_SELECTION;

    /** What the protocol calls it. */
    final String wire = name().toLowerCase(Locale.ROOT);

    /** The action that a terminal sends as a number, which is at most {@link #CUSTOM}'s. */
    static ActionName of(int code) {
        return values()[code - 1];
    }
}
