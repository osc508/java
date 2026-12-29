package io.github.osc508;

import java.util.List;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/** What the library sends for trees and announcements, before it's put in escape sequences. */
final class Payloads {
    private Payloads() {}

    /** The whole tree, as an update that stands on its own. */
    static String fullUpdate(Compiled tree, String name, long seq) {
        return new Json()
                .add("seq", seq)
                .flag("full", true)
                .add("root", tree.root)
                .add("focus", tree.focus)
                .add("name", Text.clean(name, Wired.MAX_TEXT))
                .add("presentation", tree.presentation)
                .raw("region", tree.region)
                .list(
                        "nodes",
                        tree.order.stream().map(tree.nodes::get).collect(Collectors.toList()))
                .toString();
    }

    /** What changed between two trees. */
    static final class Changes {
        final String update;

        /** It has every node, which makes it no better than a full update. */
        final boolean everything;

        private Changes(String update, boolean everything) {
            this.update = update;
            this.everything = everything;
        }
    }

    /**
     * What changed between two trees, or null if nothing did. Nodes that have gone are left for the
     * terminal to notice (§8.3).
     */
    static @Nullable Changes changes(Compiled before, Compiled after, long seq) {
        List<String> nodes =
                after.order.stream()
                        .filter(id -> !after.nodes.get(id).equals(before.nodes.get(id)))
                        .map(after.nodes::get)
                        .collect(Collectors.toList());
        boolean samePresentation = before.presentation.equals(after.presentation);
        boolean sameRegion = before.region.equals(after.region);
        if (nodes.isEmpty()
                && before.root == after.root
                && before.focus == after.focus
                && samePresentation
                && sameRegion) {
            return null;
        }
        Json update =
                new Json()
                        .add("seq", seq)
                        .add("root", before.root == after.root ? null : (Long) after.root)
                        .add("focus", before.focus == after.focus ? null : (Long) after.focus)
                        .add("presentation", samePresentation ? null : after.presentation)
                        .raw("region", sameRegion ? null : after.region)
                        .list("nodes", nodes);
        return new Changes(update.toString(), nodes.size() == after.order.size());
    }

    static String announcement(String text, Priority priority) {
        return new Json()
                .add("text", Text.clean(text, Wired.MAX_TEXT))
                .add("priority", priority.wire)
                .toString();
    }
}
