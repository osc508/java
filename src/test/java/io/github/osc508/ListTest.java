package io.github.osc508;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ListTest {
    private final Element list =
            new Element(Role.LISTBOX, "list")
                    .children(
                            new Element(Role.OPTION, "a"),
                            new Element(Role.GROUP, "more").children(new Element(Role.OPTION, "b")),
                            new Element(Role.OPTION, "c").hidden(true));

    @ParameterizedTest
    @CsvSource({
        "true, a, false, field, a",
        "true, a, true, a,",
        "true, b, true, b,",
        "true, c, true, field,",
        "true, gone, true, field,",
        "true,, true, field,",
        "false, a, true, field,",
    })
    void connectList(boolean shown, String current, boolean atItem, String focus, String active) {
        Element field = new Element(Role.COMBOBOX, "field");
        assertEquals(focus, field.connectList(shown ? list : null, current, atItem));
        assertEquals(active, field.activeDescendant());
        assertEquals(
                shown ? Collections.singletonList("list") : Collections.emptyList(),
                field.controls());
        assertEquals(shown, field.expanded());
    }

    @Test
    void textboxIsNotExpanded() {
        Element field = new Element(Role.TEXTBOX, "field");
        assertEquals("field", field.connectList(list, "a", false));
        assertNull(field.expanded());
    }
}
