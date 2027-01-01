package io.github.osc508;

import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Writes trees out for tests (§11.5). */
final class Formatter {
    private Formatter() {}

    static String format(Tree tree) {
        List<String> lines = new ArrayList<>();
        add(lines, tree.root(), "", tree.focus());
        return String.join("\n", lines);
    }

    private static void add(
            List<String> lines, Element element, String indent, @Nullable String focus) {
        Wired wired = new Wired(element);
        List<String> parts = new ArrayList<>();
        parts.add(wired.role);
        if (wired.label != null) parts.add(Json.quote(wired.label));
        if (element.secret() && element.value() != null) parts.add("value=\"\"");
        else if (wired.value != null) parts.add("value=" + Json.quote(wired.value));
        if (wired.placeholder != null) parts.add("placeholder=" + Json.quote(wired.placeholder));
        if (wired.description != null) parts.add("(" + wired.description + ")");
        if (Boolean.TRUE.equals(wired.selected)) parts.add("selected");
        if (wired.checked != null) parts.add("checked=" + wired.checked.wire);
        if (wired.pressed != null) parts.add("pressed=" + wired.pressed);
        if (wired.expanded != null) parts.add(wired.expanded ? "expanded" : "collapsed");
        if (wired.hasPopup != null) parts.add("has_popup=" + wired.hasPopup);
        if (wired.orientation != null) parts.add("orientation=" + wired.orientation);
        for (String state : wired.states) {
            if (!state.equals("multiline")) parts.add(state);
        }
        if (wired.level != null) parts.add("level=" + wired.level);
        if (wired.num != null) parts.add("num=" + Json.number(wired.num));
        if (wired.pos != null) parts.add(wired.pos + "/" + (wired.size == null ? "?" : wired.size));
        if (wired.selection != null) parts.add("caret=" + wired.selection.focus());
        List<String> actions = new ArrayList<>();
        for (ActionName action : wired.actions) actions.add(action.wire);
        for (CustomAction action : wired.customActions) actions.add(action.label());
        if (!actions.isEmpty()) parts.add("[" + String.join(", ", actions) + "]");
        String key = element.key();
        if (key != null && !key.isEmpty() && key.equals(focus)) parts.add("*");
        lines.add(indent + String.join(" ", parts));
        for (Element child : element.children()) add(lines, child, indent + "  ", focus);
    }
}
