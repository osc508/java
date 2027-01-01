package io.github.osc508;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One control and what's inside it (§7.3).
 *
 * <p>Each property has a method that sets it, and one with the same name that reads it. Those that
 * aren't set aren't sent. Set one to {@code null} to leave it out again.
 *
 * <pre>{@code
 * new Element(Role.OPTION, "file:Main.java").label("Main.java").selected(true)
 * }</pre>
 */
public final class Element {
    private Role role;
    private @Nullable String key;
    private @Nullable String label;
    private @Nullable String value;
    private @Nullable String description;
    private @Nullable String placeholder;
    private @Nullable String lang;
    private List<ActionName> actions = Collections.emptyList();
    private List<CustomAction> customActions = Collections.emptyList();
    private @Nullable Boolean selected;
    private @Nullable Checked checked;
    private @Nullable Boolean expanded;
    private @Nullable Boolean pressed;
    private @Nullable Popup hasPopup;
    private @Nullable Orientation orientation;
    private boolean busy;
    private boolean disabled;
    private boolean required;
    private boolean invalid;
    private boolean secret;
    private boolean multiline;
    private boolean multiselectable;
    private boolean readOnly;
    private @Nullable Double num;
    private @Nullable Double min;
    private @Nullable Double max;
    private @Nullable Double step;
    private @Nullable Integer pos;
    private @Nullable Integer size;
    private @Nullable Integer level;
    private @Nullable Integer rows;
    private @Nullable Integer cols;
    private @Nullable Integer row;
    private @Nullable Integer col;
    private @Nullable Live live;
    private @Nullable Selection selection;
    private @Nullable Bounds bounds;
    private List<String> labelledBy = Collections.emptyList();
    private List<String> describedBy = Collections.emptyList();
    private List<String> controls = Collections.emptyList();
    private @Nullable String activeDescendant;
    private List<Element> children = Collections.emptyList();

    /**
     * Creates an element without a key.
     *
     * @param role what the element is
     */
    public Element(Role role) {
        this(role, null);
    }

    /**
     * Creates an element.
     *
     * @param role what the element is
     * @param key see {@link #key(String)}
     */
    public Element(Role role, @Nullable String key) {
        this.role = Objects.requireNonNull(role, "role");
        this.key = key;
    }

    /**
     * Sets what the element is.
     *
     * @param role the role
     * @return this element
     */
    public Element role(Role role) {
        this.role = Objects.requireNonNull(role, "role");
        return this;
    }

    /**
     * What the element is.
     *
     * @return the role
     */
    public Role role() {
        return role;
    }

    /**
     * Names the element, and has to be the same from one tree to the next for the terminal to see
     * it as the same element. Use something that belongs to the thing shown, such as a file's path,
     * rather than its row. Keys are unique in the whole tree. An element with no key is named after
     * its parent and its place in it, and so is one whose key is already taken.
     *
     * <p>Items in a list need a key. Without one, an item that scrolls into another's place looks
     * like the same item with a new label (§7.2).
     *
     * @param key the key
     * @return this element
     */
    public Element key(@Nullable String key) {
        this.key = key;
        return this;
    }

    /**
     * Reads what {@link #key(String)} set.
     *
     * @return the key, or null if it's left out
     */
    public @Nullable String key() {
        return key;
    }

    /**
     * Sets the element's name, such as the text on a button.
     *
     * @param label the name
     * @return this element
     */
    public Element label(@Nullable String label) {
        this.label = label;
        return this;
    }

    /**
     * Reads what {@link #label(String)} set.
     *
     * @return the name, or null if it's left out
     */
    public @Nullable String label() {
        return label;
    }

    /**
     * Sets the element's text, such as what's typed in a textbox. An empty one is sent too. An
     * empty {@link Role#STATUS} needs one, so that its text is empty and not missing.
     *
     * @param value the text
     * @return this element
     */
    public Element value(@Nullable String value) {
        this.value = value;
        return this;
    }

    /**
     * Reads what {@link #value(String)} set.
     *
     * @return the text, or null if it's left out
     */
    public @Nullable String value() {
        return value;
    }

    /**
     * Says more about the element, which is read after its name.
     *
     * @param description the description
     * @return this element
     */
    public Element description(@Nullable String description) {
        this.description = description;
        return this;
    }

    /**
     * Reads what {@link #description(String)} set.
     *
     * @return the description, or null if it's left out
     */
    public @Nullable String description() {
        return description;
    }

    /**
     * Sets a hint that's shown while the element is empty.
     *
     * @param placeholder the hint
     * @return this element
     */
    public Element placeholder(@Nullable String placeholder) {
        this.placeholder = placeholder;
        return this;
    }

    /**
     * Reads what {@link #placeholder(String)} set.
     *
     * @return the hint, or null if it's left out
     */
    public @Nullable String placeholder() {
        return placeholder;
    }

    /**
     * Sets the language of the element's text, such as {@code sv}.
     *
     * @param lang the language
     * @return this element
     */
    public Element lang(@Nullable String lang) {
        this.lang = lang;
        return this;
    }

    /**
     * Reads what {@link #lang(String)} set.
     *
     * @return the language, or null if it's left out
     */
    public @Nullable String lang() {
        return lang;
    }

    /**
     * Sets the actions that the element accepts. The terminal offers no others.
     *
     * @param actions the actions
     * @return this element
     */
    public Element actions(ActionName... actions) {
        return actions(Arrays.asList(actions));
    }

    /**
     * Sets the actions that the element accepts. The terminal offers no others.
     *
     * @param actions the actions
     * @return this element
     */
    public Element actions(Collection<ActionName> actions) {
        this.actions = Collections.unmodifiableList(new ArrayList<>(actions));
        return this;
    }

    /**
     * Reads what {@link #actions(ActionName...)} set.
     *
     * @return the actions
     */
    public List<ActionName> actions() {
        return actions;
    }

    /**
     * Sets the actions of the program's own. At most 16 are sent.
     *
     * @param customActions the actions
     * @return this element
     */
    public Element customActions(CustomAction... customActions) {
        return customActions(Arrays.asList(customActions));
    }

    /**
     * Sets the actions of the program's own. At most 16 are sent.
     *
     * @param customActions the actions
     * @return this element
     */
    public Element customActions(Collection<CustomAction> customActions) {
        this.customActions = Collections.unmodifiableList(new ArrayList<>(customActions));
        return this;
    }

    /**
     * Reads what {@link #customActions(CustomAction...)} set.
     *
     * @return the actions
     */
    public List<CustomAction> customActions() {
        return customActions;
    }

    /**
     * Says whether the element is selected. {@code false} says that it can be but isn't, which is
     * different from leaving it out.
     *
     * @param selected whether it's selected
     * @return this element
     */
    public Element selected(@Nullable Boolean selected) {
        this.selected = selected;
        return this;
    }

    /**
     * Reads what {@link #selected(Boolean)} set.
     *
     * @return whether it's selected, or null if it's left out
     */
    public @Nullable Boolean selected() {
        return selected;
    }

    /**
     * Says whether the element is checked.
     *
     * @param checked whether it's checked
     * @return this element
     */
    public Element checked(boolean checked) {
        this.checked = Checked.of(checked);
        return this;
    }

    /**
     * Says whether the element is checked. Left out for one that can't be.
     *
     * @param checked whether it's checked
     * @return this element
     */
    public Element checked(@Nullable Checked checked) {
        this.checked = checked;
        return this;
    }

    /**
     * Reads what {@link #checked(Checked)} set.
     *
     * @return whether it's checked, or null if it's left out
     */
    public @Nullable Checked checked() {
        return checked;
    }

    /**
     * Says whether the element is open. Left out for one that doesn't open.
     *
     * @param expanded whether it's open
     * @return this element
     */
    public Element expanded(@Nullable Boolean expanded) {
        this.expanded = expanded;
        return this;
    }

    /**
     * Reads what {@link #expanded(Boolean)} set.
     *
     * @return whether it's open, or null if it's left out
     */
    public @Nullable Boolean expanded() {
        return expanded;
    }

    /**
     * Says whether a toggle button is pressed. Left out for other buttons.
     *
     * @param pressed whether it's pressed
     * @return this element
     */
    public Element pressed(@Nullable Boolean pressed) {
        this.pressed = pressed;
        return this;
    }

    /**
     * Reads what {@link #pressed(Boolean)} set.
     *
     * @return whether it's pressed, or null if it's left out
     */
    public @Nullable Boolean pressed() {
        return pressed;
    }

    /**
     * Says what the element opens, such as a menu for a button that opens one. Left out for one
     * that doesn't open anything of the kind. {@link #expanded(Boolean)} says whether that's open
     * now.
     *
     * @param hasPopup what it opens
     * @return this element
     */
    public Element hasPopup(@Nullable Popup hasPopup) {
        this.hasPopup = hasPopup;
        return this;
    }

    /**
     * Reads what {@link #hasPopup(Popup)} set.
     *
     * @return what it opens, or null if it's left out
     */
    public @Nullable Popup hasPopup() {
        return hasPopup;
    }

    /**
     * Says which way the element runs, if that isn't the usual way for its role. It tells people
     * which arrow keys to press. A {@code slider}, {@code tablist}, {@code toolbar}, {@code
     * menubar} and {@code separator} are usually horizontal. A {@code scrollbar}, {@code listbox},
     * {@code menu} and {@code tree} are usually vertical, and a {@code radiogroup} has no usual
     * way. Other roles can't have it (§7.3).
     *
     * @param orientation which way it runs
     * @return this element
     */
    public Element orientation(@Nullable Orientation orientation) {
        this.orientation = orientation;
        return this;
    }

    /**
     * Reads what {@link #orientation(Orientation)} set.
     *
     * @return which way it runs, or null if it's left out
     */
    public @Nullable Orientation orientation() {
        return orientation;
    }

    /**
     * Says whether the element is still changing.
     *
     * @param busy whether it's still changing
     * @return this element
     */
    public Element busy(boolean busy) {
        this.busy = busy;
        return this;
    }

    /**
     * Reads what {@link #busy(boolean)} set.
     *
     * @return whether it's still changing
     */
    public boolean busy() {
        return busy;
    }

    /**
     * Says whether the element can't be used right now. Only for a {@code button}, {@code link},
     * {@code checkbox}, {@code switch}, {@code radio}, {@code radiogroup}, {@code textbox}, {@code
     * searchbox}, {@code combobox}, {@code listbox}, {@code option}, {@code slider}, {@code
     * spinbutton}, {@code scrollbar}, {@code menu}, {@code menubar}, {@code menuitem}, {@code
     * menuitemcheckbox}, {@code menuitemradio}, {@code tablist}, {@code tab}, {@code tree}, {@code
     * treeitem}, {@code grid}, {@code row}, {@code gridcell}, {@code columnheader}, {@code
     * rowheader}, {@code group}, {@code toolbar}, or a {@code separator} that can have the focus
     * (§7.3).
     *
     * @param disabled whether it can't be used
     * @return this element
     */
    public Element disabled(boolean disabled) {
        this.disabled = disabled;
        return this;
    }

    /**
     * Reads what {@link #disabled(boolean)} set.
     *
     * @return whether it can't be used
     */
    public boolean disabled() {
        return disabled;
    }

    /**
     * Says whether the element has to be filled in. Only for a {@code checkbox}, {@code switch},
     * {@code radiogroup}, {@code textbox}, {@code searchbox}, {@code combobox}, {@code listbox},
     * {@code tree}, {@code spinbutton}, {@code gridcell}, {@code columnheader} or {@code rowheader}
     * (§7.3). A choice between radio buttons is required as a whole, so set it on the {@code
     * radiogroup} and not on each {@code radio}.
     *
     * @param required whether it has to be filled in
     * @return this element
     */
    public Element required(boolean required) {
        this.required = required;
        return this;
    }

    /**
     * Reads what {@link #required(boolean)} set.
     *
     * @return whether it has to be filled in
     */
    public boolean required() {
        return required;
    }

    /**
     * Says whether what's filled in isn't valid.
     *
     * @param invalid whether it isn't valid
     * @return this element
     */
    public Element invalid(boolean invalid) {
        this.invalid = invalid;
        return this;
    }

    /**
     * Reads what {@link #invalid(boolean)} set.
     *
     * @return whether it isn't valid
     */
    public boolean invalid() {
        return invalid;
    }

    /**
     * Says whether the element holds a secret, such as a password. Its value is never sent (§12.3).
     *
     * @param secret whether it holds a secret
     * @return this element
     */
    public Element secret(boolean secret) {
        this.secret = secret;
        return this;
    }

    /**
     * Reads what {@link #secret(boolean)} set.
     *
     * @return whether it holds a secret
     */
    public boolean secret() {
        return secret;
    }

    /**
     * Says whether the element's value can have more than one line.
     *
     * @param multiline whether it can have more than one line
     * @return this element
     */
    public Element multiline(boolean multiline) {
        this.multiline = multiline;
        return this;
    }

    /**
     * Reads what {@link #multiline(boolean)} set.
     *
     * @return whether it can have more than one line
     */
    public boolean multiline() {
        return multiline;
    }

    /**
     * Says whether more than one of the element's items can be selected.
     *
     * @param multiselectable whether more than one can be selected
     * @return this element
     */
    public Element multiselectable(boolean multiselectable) {
        this.multiselectable = multiselectable;
        return this;
    }

    /**
     * Reads what {@link #multiselectable(boolean)} set.
     *
     * @return whether more than one can be selected
     */
    public boolean multiselectable() {
        return multiselectable;
    }

    /**
     * Says whether the element can be read but not changed.
     *
     * @param readOnly whether it can't be changed
     * @return this element
     */
    public Element readOnly(boolean readOnly) {
        this.readOnly = readOnly;
        return this;
    }

    /**
     * Reads what {@link #readOnly(boolean)} set.
     *
     * @return whether it can't be changed
     */
    public boolean readOnly() {
        return readOnly;
    }

    /**
     * Sets the element's number, such as a slider's.
     *
     * @param num the number
     * @return this element
     */
    public Element num(@Nullable Number num) {
        this.num = num == null ? null : num.doubleValue();
        return this;
    }

    /**
     * Reads what {@link #num(Number)} set.
     *
     * @return the number, or null if it's left out
     */
    public @Nullable Double num() {
        return num;
    }

    /**
     * Sets the lowest that {@link #num(Number)} can be.
     *
     * @param min the lowest number
     * @return this element
     */
    public Element min(@Nullable Number min) {
        this.min = min == null ? null : min.doubleValue();
        return this;
    }

    /**
     * Reads what {@link #min(Number)} set.
     *
     * @return the lowest number, or null if it's left out
     */
    public @Nullable Double min() {
        return min;
    }

    /**
     * Sets the highest that {@link #num(Number)} can be.
     *
     * @param max the highest number
     * @return this element
     */
    public Element max(@Nullable Number max) {
        this.max = max == null ? null : max.doubleValue();
        return this;
    }

    /**
     * Reads what {@link #max(Number)} set.
     *
     * @return the highest number, or null if it's left out
     */
    public @Nullable Double max() {
        return max;
    }

    /**
     * Sets how much {@link #num(Number)} changes at a time.
     *
     * @param step the step
     * @return this element
     */
    public Element step(@Nullable Number step) {
        this.step = step == null ? null : step.doubleValue();
        return this;
    }

    /**
     * Reads what {@link #step(Number)} set.
     *
     * @return the step, or null if it's left out
     */
    public @Nullable Double step() {
        return step;
    }

    /**
     * Sets the element's place among its siblings, from 1.
     *
     * @param pos the place
     * @return this element
     */
    public Element pos(@Nullable Integer pos) {
        this.pos = pos;
        return this;
    }

    /**
     * Reads what {@link #pos(Integer)} set.
     *
     * @return the place, or null if it's left out
     */
    public @Nullable Integer pos() {
        return pos;
    }

    /**
     * Sets how many siblings there are. It may be more than the elements present, for long lists
     * that only include what's on screen.
     *
     * @param size the number of siblings
     * @return this element
     */
    public Element size(@Nullable Integer size) {
        this.size = size;
        return this;
    }

    /**
     * Reads what {@link #size(Integer)} set.
     *
     * @return the number of siblings, or null if it's left out
     */
    public @Nullable Integer size() {
        return size;
    }

    /**
     * Sets how deep a heading or a tree item is, from 1.
     *
     * @param level the level
     * @return this element
     */
    public Element level(@Nullable Integer level) {
        this.level = level;
        return this;
    }

    /**
     * Reads what {@link #level(Integer)} set.
     *
     * @return the level, or null if it's left out
     */
    public @Nullable Integer level() {
        return level;
    }

    /**
     * Sets how many rows a table has, including those that aren't present.
     *
     * @param rows the number of rows
     * @return this element
     */
    public Element rows(@Nullable Integer rows) {
        this.rows = rows;
        return this;
    }

    /**
     * Reads what {@link #rows(Integer)} set.
     *
     * @return the number of rows, or null if it's left out
     */
    public @Nullable Integer rows() {
        return rows;
    }

    /**
     * Sets how many columns a table has, including those that aren't present.
     *
     * @param cols the number of columns
     * @return this element
     */
    public Element cols(@Nullable Integer cols) {
        this.cols = cols;
        return this;
    }

    /**
     * Reads what {@link #cols(Integer)} set.
     *
     * @return the number of columns, or null if it's left out
     */
    public @Nullable Integer cols() {
        return cols;
    }

    /**
     * Sets the row the element is in, from 0.
     *
     * @param row the row
     * @return this element
     */
    public Element row(@Nullable Integer row) {
        this.row = row;
        return this;
    }

    /**
     * Reads what {@link #row(Integer)} set.
     *
     * @return the row, or null if it's left out
     */
    public @Nullable Integer row() {
        return row;
    }

    /**
     * Sets the column the element is in, from 0.
     *
     * @param col the column
     * @return this element
     */
    public Element col(@Nullable Integer col) {
        this.col = col;
        return this;
    }

    /**
     * Reads what {@link #col(Integer)} set.
     *
     * @return the column, or null if it's left out
     */
    public @Nullable Integer col() {
        return col;
    }

    /**
     * Sets how changes to the element are announced.
     *
     * @param live how changes are announced
     * @return this element
     */
    public Element live(@Nullable Live live) {
        this.live = live;
        return this;
    }

    /**
     * Reads what {@link #live(Live)} set.
     *
     * @return how changes are announced, or null if it's left out
     */
    public @Nullable Live live() {
        return live;
    }

    /**
     * Sets the caret or selection in {@link #value(String)}.
     *
     * @param selection the selection
     * @return this element
     */
    public Element selection(@Nullable Selection selection) {
        this.selection = selection;
        return this;
    }

    /**
     * Reads what {@link #selection(Selection)} set.
     *
     * @return the selection, or null if it's left out
     */
    public @Nullable Selection selection() {
        return selection;
    }

    /**
     * Says where the element is on screen.
     *
     * @param bounds the cells
     * @return this element
     */
    public Element bounds(@Nullable Bounds bounds) {
        this.bounds = bounds;
        return this;
    }

    /**
     * Reads what {@link #bounds(Bounds)} set.
     *
     * @return the cells, or null if it's left out
     */
    public @Nullable Bounds bounds() {
        return bounds;
    }

    /**
     * Sets the keys of the elements that name this one.
     *
     * @param labelledBy the keys
     * @return this element
     */
    public Element labelledBy(String... labelledBy) {
        return labelledBy(Arrays.asList(labelledBy));
    }

    /**
     * Sets the keys of the elements that name this one.
     *
     * @param labelledBy the keys
     * @return this element
     */
    public Element labelledBy(Collection<String> labelledBy) {
        this.labelledBy = Collections.unmodifiableList(new ArrayList<>(labelledBy));
        return this;
    }

    /**
     * Reads what {@link #labelledBy(String...)} set.
     *
     * @return the keys
     */
    public List<String> labelledBy() {
        return labelledBy;
    }

    /**
     * Sets the keys of the elements that describe this one.
     *
     * @param describedBy the keys
     * @return this element
     */
    public Element describedBy(String... describedBy) {
        return describedBy(Arrays.asList(describedBy));
    }

    /**
     * Sets the keys of the elements that describe this one.
     *
     * @param describedBy the keys
     * @return this element
     */
    public Element describedBy(Collection<String> describedBy) {
        this.describedBy = Collections.unmodifiableList(new ArrayList<>(describedBy));
        return this;
    }

    /**
     * Reads what {@link #describedBy(String...)} set.
     *
     * @return the keys
     */
    public List<String> describedBy() {
        return describedBy;
    }

    /**
     * Sets the keys of the elements that this one changes, such as the results of a search field.
     *
     * @param controls the keys
     * @return this element
     */
    public Element controls(String... controls) {
        return controls(Arrays.asList(controls));
    }

    /**
     * Sets the keys of the elements that this one changes, such as the results of a search field.
     *
     * @param controls the keys
     * @return this element
     */
    public Element controls(Collection<String> controls) {
        this.controls = Collections.unmodifiableList(new ArrayList<>(controls));
        return this;
    }

    /**
     * Reads what {@link #controls(String...)} set.
     *
     * @return the keys
     */
    public List<String> controls() {
        return controls;
    }

    /**
     * Sets the key of the focused element's current item, such as the highlighted result of a
     * search field.
     *
     * @param activeDescendant the key
     * @return this element
     */
    public Element activeDescendant(@Nullable String activeDescendant) {
        this.activeDescendant = activeDescendant;
        return this;
    }

    /**
     * Reads what {@link #activeDescendant(String)} set.
     *
     * @return the key, or null if it's left out
     */
    public @Nullable String activeDescendant() {
        return activeDescendant;
    }

    /**
     * Sets what's inside the element.
     *
     * @param children the elements
     * @return this element
     */
    public Element children(Element... children) {
        return children(Arrays.asList(children));
    }

    /**
     * Sets what's inside the element.
     *
     * @param children the elements
     * @return this element
     */
    public Element children(Collection<Element> children) {
        this.children = Collections.unmodifiableList(new ArrayList<>(children));
        return this;
    }

    /**
     * Reads what {@link #children(Element...)} set.
     *
     * @return the elements
     */
    public List<Element> children() {
        return children;
    }

    /**
     * Connects this text field to the list that it filters (§7.10). It sets what the field controls
     * and its active descendant, and whether it's expanded if it's a combobox. An item that isn't
     * in the list doesn't count. The field and the list need keys.
     *
     * @param list the list, or null while it isn't showing
     * @param current the key of the item that Enter would choose, or null
     * @param atItem whether the user went to that item, such as with the arrow keys. It has to be
     *     false again as soon as a key edits the text or moves the caret, because screen readers
     *     only echo typing while the field has the focus.
     * @return the key to use as the tree's focus
     */
    public @Nullable String connectList(
            @Nullable Element list, @Nullable String current, boolean atItem) {
        if (role == Role.COMBOBOX) {
            expanded = list != null;
        }
        String listKey = list == null ? null : list.key;
        controls = listKey == null ? Collections.emptyList() : Collections.singletonList(listKey);
        boolean isShown = list != null && current != null && list.shows(current);
        activeDescendant = isShown && !atItem ? current : null;
        return isShown && atItem ? current : key;
    }

    /** Says whether something inside has the key. */
    private boolean shows(String key) {
        return children.stream().anyMatch(child -> key.equals(child.key) || child.shows(key));
    }
}
