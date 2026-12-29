package io.github.osc508;

import org.jspecify.annotations.Nullable;

/** One of the terminal's messages (§5). */
interface Message {
    /** What the terminal can take (§5.1). */
    final class Capabilities implements Message {
        private static final int LEAST_CHUNK = 4 * 1024;
        private static final int LEAST_MESSAGE = 256 * 1024;
        private static final int LEAST_NODES = 2000;

        /** What every terminal has to accept. */
        static final Capabilities LEAST = new Capabilities(0, 0, 0, null);

        /** The largest single escape sequence, in bytes. */
        final int chunk;

        /** The largest message, in bytes of JSON. */
        final int message;

        final int nodes;

        /**
         * What the terminal wants back in every sequence, to tell the program from text that is
         * only printed (§6.2). Never log it. Terminals from before draft 0.3.25 have none.
         */
        final @Nullable String key;

        Capabilities(long chunk, long message, long nodes, @Nullable String key) {
            this.chunk = atLeast(LEAST_CHUNK, chunk);
            this.message = atLeast(LEAST_MESSAGE, message);
            this.nodes = atLeast(LEAST_NODES, nodes);
            this.key = key;
        }

        private static int atLeast(int least, long value) {
            return (int) Math.min(Math.max(value, least), Integer.MAX_VALUE);
        }
    }

    /** Someone wants trees. */
    final class Demand implements Message {
        /** The terminal rejected an update, rather than a consumer starting to want trees (§5). */
        final boolean resync;

        Demand(boolean resync) {
            this.resync = resync;
        }
    }

    /** No one wants trees any more. */
    final class Idle implements Message {}

    /** A consumer acts on an element. */
    final class NodeAction implements Message {
        /** The id of the element to act on. */
        final long node;

        /** What to do, without the element's key. */
        final ActionRequest request;

        NodeAction(long node, ActionRequest request) {
            this.node = node;
            this.request = request;
        }
    }
}
