package io.github.osc508;

/** Carries a {@link TreeError} out of the middle of a tree. It never leaves the library. */
final class TreeException extends Exception {
    private static final long serialVersionUID = 1;

    final TreeError error;

    TreeException(TreeError error) {
        super(error.message(), null, false, false);
        this.error = error;
    }
}
