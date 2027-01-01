package io.github.osc508;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * A copy of an element that fits the limits (§13) and the rules on text (§12.1). Text that's too
 * long is cut.
 */
final class Wired {
    static final int MAX_TEXT = 1024;
    private static final int MAX_VALUE = 16 * 1024;
    private static final int MAX_CUSTOM_ACTIONS = 16;

    /** The most columns or rows a terminal can have. */
    static final int MAX_CELLS = 65535;

    final String role;
    final @Nullable String label;
    final @Nullable String value;
    final @Nullable String description;
    final @Nullable String placeholder;
    final @Nullable String lang;
    final List<ActionName> actions = new ArrayList<>();
    final List<CustomAction> customActions = new ArrayList<>();
    final @Nullable Boolean selected;
    final @Nullable Checked checked;
    final @Nullable Boolean expanded;
    final @Nullable Boolean pressed;
    final @Nullable String hasPopup;
    final @Nullable String orientation;

    /** The names of the states that are on, in the protocol's order. */
    final List<String> states = new ArrayList<>();

    final @Nullable Double num;
    final @Nullable Double min;
    final @Nullable Double max;
    final @Nullable Double step;
    final @Nullable Integer pos;
    final @Nullable Integer size;
    final @Nullable Integer level;
    final @Nullable Integer rows;
    final @Nullable Integer cols;
    final @Nullable Integer row;
    final @Nullable Integer col;
    final @Nullable String live;
    final @Nullable Selection selection;
    final @Nullable Bounds bounds;

    /** Whether the element's value can have more than one line. */
    final boolean hasLines;

    Wired(Element element) {
        Role kind = element.role();
        hasLines =
                element.multiline()
                        || kind == Role.DOCUMENT
                        || kind == Role.CODE
                        || kind == Role.LOG;
        role = kind.wire;
        label = brief(element.label());
        description = brief(element.description());
        placeholder = brief(element.placeholder());
        lang = brief(element.lang());
        // A secret's value stays here, and so does how long it is (§12.3).
        String text = element.secret() ? null : element.value();
        value = text == null ? null : Text.clean(text, MAX_VALUE, hasLines);
        Selection selected = element.secret() ? null : element.selection();
        selection = selected == null ? null : inside(selected, value == null ? "" : value);
        for (ActionName action : element.actions()) {
            // The custom ones are listed by their labels instead (§9.1).
            if (action != ActionName.CUSTOM) actions.add(action);
        }
        for (CustomAction action : element.customActions()) {
            if (action.id() >= 1
                    && action.id() <= 65535
                    && customActions.size() < MAX_CUSTOM_ACTIONS) {
                String name = Text.clean(action.label(), MAX_TEXT);
                customActions.add(new CustomAction(action.id(), name));
            }
        }
        this.selected = element.selected();
        checked = element.checked();
        expanded = element.expanded();
        pressed = element.pressed();
        Popup popup = element.hasPopup();
        hasPopup = popup == null ? null : popup.wire;
        Orientation way = element.orientation();
        orientation = way == null ? null : way.wire;
        state("busy", element.busy());
        state("disabled", element.disabled());
        state("required", element.required());
        state("invalid", element.invalid());
        state("secret", element.secret());
        state("multiline", element.multiline());
        state("multiselectable", element.multiselectable());
        state("readonly", element.readOnly());
        num = finite(element.num());
        min = finite(element.min());
        max = finite(element.max());
        step = finite(element.step());
        pos = from(1, element.pos());
        size = from(1, element.size());
        level = from(1, element.level());
        rows = from(1, element.rows());
        cols = from(1, element.cols());
        row = from(0, element.row());
        col = from(0, element.col());
        Live changes = element.live();
        live = changes == null ? null : changes.wire;
        Bounds cells = element.bounds();
        bounds = cells == null ? null : visible(cells);
    }

    /** Adds everything but what depends on other elements. */
    Json write(Json json) {
        json.add("role", role)
                .add("label", label)
                .add("value", value)
                .add("description", description)
                .add("placeholder", placeholder)
                .add("lang", lang)
                .list(
                        "actions",
                        actions.stream()
                                .map(action -> Json.quote(action.wire))
                                .collect(Collectors.toList()))
                .list(
                        "custom_actions",
                        customActions.stream()
                                .map(
                                        action ->
                                                new Json()
                                                        .add("id", action.id())
                                                        .add("label", action.label())
                                                        .toString())
                                .collect(Collectors.toList()))
                .add("selected", selected)
                .raw(
                        "checked",
                        checked == null
                                ? null
                                : checked == Checked.MIXED ? "\"mixed\"" : checked.wire)
                .add("expanded", expanded)
                .add("pressed", pressed)
                .add("has_popup", hasPopup)
                .add("orientation", orientation);
        for (String state : states) json.flag(state, true);
        json.add("num", num)
                .add("min", min)
                .add("max", max)
                .add("step", step)
                .add("pos", pos)
                .add("size", size)
                .add("level", level)
                .add("rows", rows)
                .add("cols", cols)
                .add("row", row)
                .add("col", col)
                .add("live", live);
        if (selection != null) {
            Json ends =
                    new Json().add("anchor", selection.anchor()).add("focus", selection.focus());
            json.raw("selection", ends.toString());
        }
        if (bounds != null) {
            json.raw(
                    "bounds",
                    "["
                            + bounds.col()
                            + ","
                            + bounds.row()
                            + ","
                            + bounds.cols()
                            + ","
                            + bounds.rows()
                            + "]");
        }
        return json;
    }

    private void state(String name, boolean on) {
        if (on) states.add(name);
    }

    private static @Nullable String brief(@Nullable String text) {
        return text == null || text.isEmpty() ? null : Text.clean(text, MAX_TEXT);
    }

    private static Selection inside(Selection selection, String value) {
        int length = Text.codePoints(value, Integer.MAX_VALUE);
        return new Selection(clamp(selection.anchor(), length), clamp(selection.focus(), length));
    }

    private static @Nullable Double finite(@Nullable Double value) {
        return value == null || value.isNaN() || value.isInfinite() ? null : value;
    }

    private static @Nullable Integer from(int least, @Nullable Integer value) {
        return value == null || value < least ? null : value;
    }

    private static int clamp(long value, int most) {
        return (int) Math.min(Math.max(value, 0), most);
    }

    /** The cells that bounds cover, without what's above or to the left of the screen (§7.5). */
    private static Bounds visible(Bounds bounds) {
        int left = clamp(bounds.col(), MAX_CELLS);
        int top = clamp(bounds.row(), MAX_CELLS);
        return new Bounds(
                left,
                top,
                clamp((long) bounds.col() + bounds.cols() - left, MAX_CELLS),
                clamp((long) bounds.row() + bounds.rows() - top, MAX_CELLS));
    }
}
