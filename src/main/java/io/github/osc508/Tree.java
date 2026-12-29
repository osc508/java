package io.github.osc508;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** A program's whole interface, as it is on screen now. */
public final class Tree {
    private Element root;
    private @Nullable String focus;
    private Presentation presentation = Presentation.REPLACE;
    private @Nullable Region region;

    /**
     * Creates a tree.
     *
     * @param root the element that everything else is in
     */
    public Tree(Element root) {
        this.root = Objects.requireNonNull(root, "root");
    }

    /**
     * Sets the element that everything else is in.
     *
     * @param root the element
     * @return this tree
     */
    public Tree root(Element root) {
        this.root = Objects.requireNonNull(root, "root");
        return this;
    }

    /**
     * The element that everything else is in.
     *
     * @return the element
     */
    public Element root() {
        return root;
    }

    /**
     * Sets the element the user's attention is on. Left out, or missing from the tree, means the
     * root.
     *
     * @param focus the element's key
     * @return this tree
     */
    public Tree focus(@Nullable String focus) {
        this.focus = focus;
        return this;
    }

    /**
     * Reads what {@link #focus(String)} set.
     *
     * @return the element's key, or null if it's left out
     */
    public @Nullable String focus() {
        return focus;
    }

    /**
     * Says whether the tree stands in for the terminal's text or adds to it. It stands in for it
     * unless this says otherwise.
     *
     * @param presentation which of the two
     * @return this tree
     */
    public Tree presentation(Presentation presentation) {
        this.presentation = Objects.requireNonNull(presentation, "presentation");
        return this;
    }

    /**
     * Reads what {@link #presentation(Presentation)} set.
     *
     * @return whether the tree stands in for the text or adds to it
     */
    public Presentation presentation() {
        return presentation;
    }

    /**
     * Sets the part of the screen the program draws in. Left out for fullscreen programs.
     *
     * @param region the region
     * @return this tree
     */
    public Tree region(@Nullable Region region) {
        this.region = region;
        return this;
    }

    /**
     * Reads what {@link #region(Region)} set.
     *
     * @return the region, or null if it's left out
     */
    public @Nullable Region region() {
        return region;
    }

    /**
     * Writes the tree out as it would be sent, for a test to compare, one element to a line,
     * without a terminal (§11.5):
     *
     * <pre>
     * group "Files"
     *   option "Main.java" selected 1/2 [click] *
     * </pre>
     *
     * <p>The focus is marked with a star. Don't log the result: it has everything that's on screen
     * in it (§12.4).
     *
     * @return the lines, with no line break after the last
     */
    public String format() {
        return Formatter.format(this);
    }
}
