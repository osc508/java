package io.github.osc508;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** An action of the program's own (§9.2). */
public final class CustomAction {
    private final int id;
    private final String label;

    /**
     * Creates one.
     *
     * @param id from 1 to 65535
     * @param label what the user is told it does
     */
    public CustomAction(int id, String label) {
        this.id = id;
        this.label = Objects.requireNonNull(label, "label");
    }

    /**
     * From 1 to 65535.
     *
     * @return from 1 to 65535
     */
    public int id() {
        return id;
    }

    /**
     * What the user is told it does.
     *
     * @return what the user is told it does
     */
    public String label() {
        return label;
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof CustomAction
                && id == ((CustomAction) other).id
                && label.equals(((CustomAction) other).label);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, label);
    }

    @Override
    public String toString() {
        return "CustomAction[id=" + id + ", label=" + label + "]";
    }
}
