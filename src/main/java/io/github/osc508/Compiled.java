package io.github.osc508;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A tree with ids. Nodes are kept as their JSON, so a later change to the program's elements can't
 * reach them.
 */
final class Compiled {
    /** What the client needs to know about an element that the terminal has. */
    static final class Placed {
        final String key;
        final List<ActionName> actions;
        final List<CustomAction> customActions;
        final boolean hasLines;

        Placed(String key, Wired wired) {
            this.key = key;
            actions = wired.actions;
            customActions = wired.customActions;
            hasLines = wired.hasLines;
        }

        /** Whether the element listed the action. */
        boolean takes(ActionRequest request) {
            if (request.name() != ActionName.CUSTOM) return actions.contains(request.name());
            for (CustomAction action : customActions) {
                if (request.customId() != null && request.customId() == action.id()) return true;
            }
            return false;
        }
    }

    final long root;
    final long focus;
    final String presentation;

    /** As JSON, which is {@code null} without one. */
    final String region;

    /** The ids in reading order. */
    final List<Long> order = new ArrayList<>();

    final Map<Long, String> nodes = new HashMap<>();
    final Map<Long, Placed> placed = new HashMap<>();

    Compiled(long root, long focus, String presentation, String region) {
        this.root = root;
        this.focus = focus;
        this.presentation = presentation;
        this.region = region;
    }
}
