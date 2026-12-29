package io.github.osc508;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Gives elements ids that stay the same for as long as their keys do. */
final class Compiler {
    // Limits that hold whatever the terminal advertises (§13).
    private static final int MAX_DEPTH = 64;
    private static final int MAX_CHILDREN = 2000;

    private Map<String, Long> ids = new HashMap<>();
    private long last;

    /** An element that has its id. */
    private static final class Entry {
        final Element element;
        final long id;
        final String key;
        final List<String> children = new ArrayList<>();

        Entry(Element element, long id, String key) {
            this.element = element;
            this.id = id;
            this.key = key;
        }
    }

    /** One tree on its way through. */
    private final class Pass {
        final int maxNodes;
        final List<Entry> entries = new ArrayList<>();
        final Map<String, Long> used = new HashMap<>();

        Pass(int maxNodes) {
            this.maxNodes = maxNodes;
        }

        long place(Element element, String fallback, int depth) throws TreeException {
            List<Element> children = element.children();
            if (depth > MAX_DEPTH) throw new TreeException(TreeError.TOO_DEEP);
            if (children.size() > MAX_CHILDREN) {
                throw new TreeException(TreeError.TOO_MANY_CHILDREN);
            }
            if (used.size() >= maxNodes) throw new TreeException(TreeError.TOO_MANY_NODES);
            String key = element.key();
            // A second element with a key is named after its place, so that the rest of the tree
            // still gets through.
            if (key == null || key.isEmpty() || used.containsKey(key)) key = fallback;
            while (used.containsKey(key)) key += "\0";
            long id = ids.computeIfAbsent(key, unused -> ++last);
            used.put(key, id);
            Entry entry = new Entry(element, id, key);
            entries.add(entry);
            for (int i = 0; i < children.size(); i++) {
                long child = place(children.get(i), key + "\0/" + i, depth + 1);
                entry.children.add(Long.toString(child));
            }
            return id;
        }

        @Nullable Long find(@Nullable String key) {
            return key == null || key.isEmpty() ? null : used.get(key);
        }

        List<String> related(List<String> keys) {
            List<String> found = new ArrayList<>(keys.size());
            for (String key : keys) {
                Long id = find(key);
                if (id != null) found.add(id.toString());
            }
            return found;
        }
    }

    Compiled compile(Tree tree, int maxNodes) throws TreeException {
        // Ids first, because relationships can point forwards.
        Pass pass = new Pass(maxNodes);
        long root = pass.place(tree.root(), "\0root", 1);
        Long focus = pass.find(tree.focus());
        Compiled compiled =
                new Compiled(
                        root,
                        focus == null ? root : focus,
                        tree.presentation().wire,
                        region(tree.region()));
        for (Entry entry : pass.entries) {
            Element element = entry.element;
            Wired wired = new Wired(element);
            Json node =
                    wired.write(new Json().add("id", entry.id))
                            .list("children", entry.children)
                            .list("labelled_by", pass.related(element.labelledBy()))
                            .list("described_by", pass.related(element.describedBy()))
                            .list("controls", pass.related(element.controls()))
                            .add("active_descendant", pass.find(element.activeDescendant()));
            compiled.order.add(entry.id);
            compiled.nodes.put(entry.id, node.toString());
            compiled.placed.put(entry.id, new Compiled.Placed(entry.key, wired));
        }
        // Drops ids that have been gone a while, so scrolling through a long history doesn't keep
        // every row of it.
        if (ids.size() >= 4096 + 4 * pass.used.size()) ids = pass.used;
        return compiled;
    }

    /**
     * A region that terminals take (§8.6). One without rows, or with more than a terminal can have,
     * is no region, and a cursor outside it is on the last row.
     */
    private static String region(@Nullable Region region) {
        if (region == null || region.rows() < 1 || region.rows() > Wired.MAX_CELLS) return "null";
        Integer cursor = region.cursor();
        boolean inside = cursor != null && cursor >= 0 && cursor < region.rows();
        return new Json()
                .add("rows", region.rows())
                .add("cursor", inside ? cursor : null)
                .toString();
    }
}
