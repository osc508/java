package io.github.osc508;

/**
 * Why a tree can't be sent. These are bugs in the program: the terminal would turn the tree down
 * too, and it still has the last one that could be sent.
 */
public enum TreeError {
    /** The tree is more than 64 levels deep. */
    TOO_DEEP("osc508: the tree is more than 64 levels deep"),

    /** An element has more than 2000 children. */
    TOO_MANY_CHILDREN("osc508: an element has more than 2000 children"),

    /** The tree has more elements than the terminal takes. */
    TOO_MANY_NODES("osc508: the tree has more nodes than the terminal takes"),

    /** The update is larger than the terminal takes. */
    TOO_LARGE("osc508: the update is larger than the terminal takes");

    private final String message;

    TreeError(String message) {
        this.message = message;
    }

    /**
     * What's wrong, in words. It has none of the tree's text in it, so it's safe to log.
     *
     * @return a sentence for a log
     */
    public String message() {
        return message;
    }
}
