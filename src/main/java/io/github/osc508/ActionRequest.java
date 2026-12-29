package io.github.osc508;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** Something a consumer asked the program to do. */
public final class ActionRequest {
    private final String key;
    private final ActionName name;
    private final @Nullable Integer customId;
    private final @Nullable String value;
    private final @Nullable Double num;
    private final @Nullable Selection selection;

    /**
     * Creates a request for an action that needs nothing more. The client makes these, so this and
     * the methods that make others are for a program's tests.
     *
     * @param key the key of the element to act on
     * @param name what to do
     */
    public ActionRequest(String key, ActionName name) {
        this(key, name, null, null, null, null);
    }

    private ActionRequest(
            String key,
            ActionName name,
            @Nullable Integer customId,
            @Nullable String value,
            @Nullable Double num,
            @Nullable Selection selection) {
        this.key = Objects.requireNonNull(key, "key");
        this.name = Objects.requireNonNull(name, "name");
        this.customId = customId;
        this.value = value;
        this.num = num;
        this.selection = selection;
    }

    /**
     * Creates a request for one of an element's own actions.
     *
     * @param key the key of the element to act on
     * @param id the action's id
     * @return the request
     */
    public static ActionRequest custom(String key, int id) {
        return new ActionRequest(key, ActionName.CUSTOM, id, null, null, null);
    }

    /**
     * Creates a request to change an element's text.
     *
     * @param key the key of the element to act on
     * @param value the new text
     * @return the request
     */
    public static ActionRequest setValue(String key, String value) {
        return new ActionRequest(key, ActionName.SET_VALUE, null, value, null, null);
    }

    /**
     * Creates a request to change an element's number.
     *
     * @param key the key of the element to act on
     * @param num the new number
     * @return the request
     */
    public static ActionRequest setNum(String key, double num) {
        return new ActionRequest(key, ActionName.SET_VALUE, null, null, num, null);
    }

    /**
     * Creates a request to move the caret or the selection in an element's text.
     *
     * @param key the key of the element to act on
     * @param selection the new selection
     * @return the request
     */
    public static ActionRequest setSelection(String key, Selection selection) {
        return new ActionRequest(key, ActionName.SET_SELECTION, null, null, null, selection);
    }

    /** The same request for an element, whose value may have lines or not. */
    ActionRequest on(String key, boolean lines) {
        String typed = value == null ? null : Text.typed(value, lines);
        return new ActionRequest(key, name, customId, typed, num, selection);
    }

    /**
     * The key of the element to act on.
     *
     * @return the key
     */
    public String key() {
        return key;
    }

    /**
     * What to do.
     *
     * @return the action's name
     */
    public ActionName name() {
        return name;
    }

    /**
     * For {@link ActionName#CUSTOM}, the id of one of the element's {@link
     * Element#customActions(CustomAction...) custom actions}.
     *
     * @return the id, or null for other actions
     */
    public @Nullable Integer customId() {
        return customId;
    }

    /**
     * For {@link ActionName#SET_VALUE}, the new text, unless {@link #num()} is there. It has no
     * control characters, except for line breaks and tabs if the element is multiline.
     *
     * @return the text, or null for other actions
     */
    public @Nullable String value() {
        return value;
    }

    /**
     * For {@link ActionName#SET_VALUE} on an element with a number, the new one.
     *
     * @return the number, or null for other actions
     */
    public @Nullable Double num() {
        return num;
    }

    /**
     * For {@link ActionName#SET_SELECTION}, the new selection. Convert it with {@link
     * Selection#anchorIndex} and {@link Selection#focusIndex} before using it on a string.
     *
     * @return the selection, or null for other actions
     */
    public @Nullable Selection selection() {
        return selection;
    }

    @Override
    public boolean equals(@Nullable Object other) {
        if (!(other instanceof ActionRequest)) return false;
        ActionRequest that = (ActionRequest) other;
        return key.equals(that.key)
                && name == that.name
                && Objects.equals(customId, that.customId)
                && Objects.equals(value, that.value)
                && Objects.equals(num, that.num)
                && Objects.equals(selection, that.selection);
    }

    @Override
    public int hashCode() {
        return Objects.hash(key, name, customId, value, num, selection);
    }

    /** Leaves the value out, because it can be anything the user typed (§12.4). */
    @Override
    public String toString() {
        return "ActionRequest[key=" + key + ", name=" + name + "]";
    }
}
