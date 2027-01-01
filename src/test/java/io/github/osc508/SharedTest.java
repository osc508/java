package io.github.osc508;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.function.ThrowingConsumer;

/**
 * The spec's shared examples: what a terminal sends, and what a program sends for a tree.
 * replies.json and trees.json are copies of the ones in
 * https://github.com/osc508/spec/tree/main/tests.
 */
class SharedTest {
    private static Stream<DynamicTest> examples(String file, ThrowingConsumer<JsonObject> test)
            throws IOException {
        List<DynamicTest> tests = new ArrayList<>();
        try (Reader reader =
                new InputStreamReader(
                        SharedTest.class.getResourceAsStream("/" + file), StandardCharsets.UTF_8)) {
            for (JsonElement json : JsonParser.parseReader(reader).getAsJsonArray()) {
                JsonObject example = json.getAsJsonObject();
                String name = example.get("name").getAsString();
                tests.add(DynamicTest.dynamicTest(name, () -> test.accept(example)));
            }
        }
        return tests.stream();
    }

    @TestFactory
    Stream<DynamicTest> replies() throws IOException {
        return examples(
                "replies.json",
                example -> {
                    JsonObject node = example.getAsJsonObject("node");
                    boolean lines = node != null && node.has("multiline");
                    Scanner scanner = new Scanner();
                    JsonArray found = new JsonArray();
                    for (JsonElement read : example.getAsJsonArray("reads")) {
                        for (String sequence : scanner.scan(read.getAsString()).sequences) {
                            Message message = Wire.read(sequence);
                            if (message != null) found.add(describe(message, lines));
                        }
                    }
                    assertEquals(example.get("expect"), found);
                });
    }

    /** A message as the examples write it. */
    private static JsonObject describe(Message message, boolean lines) {
        JsonObject json = new JsonObject();
        if (message instanceof Message.Capabilities) {
            Message.Capabilities capabilities = (Message.Capabilities) message;
            json.addProperty("kind", "capabilities");
            json.addProperty("chunk", capabilities.chunk);
            json.addProperty("message", capabilities.message);
            json.addProperty("nodes", capabilities.nodes);
            if (capabilities.key != null) json.addProperty("key", capabilities.key);
        } else if (message instanceof Message.Demand) {
            json.addProperty("kind", "demand");
            json.addProperty("reason", ((Message.Demand) message).resync ? 1 : 0);
        } else if (message instanceof Message.Idle) {
            json.addProperty("kind", "idle");
        } else {
            Message.NodeAction action = (Message.NodeAction) message;
            ActionRequest request = action.request.on("", lines);
            json.addProperty("kind", "action");
            json.addProperty("node", action.node);
            json.addProperty("action", request.name().wire);
            if (request.customId() != null) json.addProperty("custom_id", request.customId());
            if (request.value() != null) json.addProperty("value", request.value());
            if (request.num() != null) json.addProperty("num", request.num());
            if (request.selection() != null) {
                json.addProperty("anchor", request.selection().anchor());
                json.addProperty("focus", request.selection().focus());
            }
        }
        return json;
    }

    @TestFactory
    Stream<DynamicTest> trees() throws IOException {
        return examples(
                "trees.json",
                example -> {
                    Compiler compiler = new Compiler();
                    Tree tree = readTree(example.getAsJsonObject("tree"));
                    assertEquals(example.get("format").getAsString(), tree.format());
                    Compiled first = compiler.compile(tree, 2000);
                    assertEquals(
                            example.get("update"),
                            JsonParser.parseString(Payloads.fullUpdate(first, "t", 1)));
                    if (!example.has("then")) return;
                    Tree then = readTree(example.getAsJsonObject("then"));
                    Payloads.Changes changes =
                            Payloads.changes(first, compiler.compile(then, 2000), 2);
                    assertEquals(
                            example.get("change"),
                            changes == null
                                    ? JsonNull.INSTANCE
                                    : JsonParser.parseString(changes.update));
                });
    }

    private static Tree readTree(JsonObject json) {
        Tree tree = new Tree(readElement(json.getAsJsonObject("root")));
        if (json.has("focus")) tree.focus(json.get("focus").getAsString());
        if (json.has("presentation")) {
            tree.presentation(read(Presentation.class, json.get("presentation")));
        }
        if (json.has("region")) {
            JsonObject region = json.getAsJsonObject("region");
            JsonElement cursor = region.get("cursor");
            tree.region(
                    new Region(
                            region.get("rows").getAsInt(),
                            cursor == null ? null : (Integer) cursor.getAsInt()));
        }
        return tree;
    }

    /** One of an enum's constants from what the protocol calls it. */
    private static <T extends Enum<T>> T read(Class<T> type, JsonElement json) {
        String wire = json.getAsString().replace("_", "").toUpperCase(Locale.ROOT);
        for (T constant : type.getEnumConstants()) {
            if (constant.name().replace("_", "").equals(wire)) return constant;
        }
        throw new IllegalArgumentException(json.toString());
    }

    /** An element as the examples write it. It fails on a field that it doesn't know. */
    private static Element readElement(JsonObject json) {
        Element element = new Element(read(Role.class, json.get("role")));
        for (Map.Entry<String, JsonElement> field : json.entrySet()) {
            set(element, field.getKey(), field.getValue());
        }
        return element;
    }

    private static void set(Element element, String name, JsonElement json) {
        switch (name) {
            case "role":
                break;
            case "key":
                element.key(json.getAsString());
                break;
            case "label":
                element.label(json.getAsString());
                break;
            case "value":
                element.value(json.getAsString());
                break;
            case "description":
                element.description(json.getAsString());
                break;
            case "placeholder":
                element.placeholder(json.getAsString());
                break;
            case "lang":
                element.lang(json.getAsString());
                break;
            case "actions":
                List<ActionName> actions = new ArrayList<>();
                each(json, action -> actions.add(read(ActionName.class, action)));
                element.actions(actions);
                break;
            case "custom_actions":
                List<CustomAction> custom = new ArrayList<>();
                each(
                        json,
                        action -> {
                            JsonObject fields = action.getAsJsonObject();
                            int id = fields.get("id").getAsInt();
                            custom.add(new CustomAction(id, fields.get("label").getAsString()));
                        });
                element.customActions(custom);
                break;
            case "selected":
                element.selected(json.getAsBoolean());
                break;
            case "checked":
                element.checked(read(Checked.class, json));
                break;
            case "expanded":
                element.expanded(json.getAsBoolean());
                break;
            case "pressed":
                element.pressed(json.getAsBoolean());
                break;
            case "has_popup":
                element.hasPopup(read(Popup.class, json));
                break;
            case "orientation":
                element.orientation(read(Orientation.class, json));
                break;
            case "busy":
                element.busy(json.getAsBoolean());
                break;
            case "disabled":
                element.disabled(json.getAsBoolean());
                break;
            case "required":
                element.required(json.getAsBoolean());
                break;
            case "invalid":
                element.invalid(json.getAsBoolean());
                break;
            case "secret":
                element.secret(json.getAsBoolean());
                break;
            case "multiline":
                element.multiline(json.getAsBoolean());
                break;
            case "multiselectable":
                element.multiselectable(json.getAsBoolean());
                break;
            case "readonly":
                element.readOnly(json.getAsBoolean());
                break;
            case "num":
                element.num(json.getAsDouble());
                break;
            case "min":
                element.min(json.getAsDouble());
                break;
            case "max":
                element.max(json.getAsDouble());
                break;
            case "step":
                element.step(json.getAsDouble());
                break;
            case "pos":
                element.pos(json.getAsInt());
                break;
            case "size":
                element.size(json.getAsInt());
                break;
            case "level":
                element.level(json.getAsInt());
                break;
            case "rows":
                element.rows(json.getAsInt());
                break;
            case "cols":
                element.cols(json.getAsInt());
                break;
            case "row":
                element.row(json.getAsInt());
                break;
            case "col":
                element.col(json.getAsInt());
                break;
            case "live":
                element.live(read(Live.class, json));
                break;
            case "selection":
                JsonObject ends = json.getAsJsonObject();
                element.selection(
                        new Selection(ends.get("anchor").getAsInt(), ends.get("focus").getAsInt()));
                break;
            case "bounds":
                JsonArray cells = json.getAsJsonArray();
                element.bounds(
                        new Bounds(
                                cells.get(0).getAsInt(),
                                cells.get(1).getAsInt(),
                                cells.get(2).getAsInt(),
                                cells.get(3).getAsInt()));
                break;
            case "labelled_by":
                element.labelledBy(strings(json));
                break;
            case "described_by":
                element.describedBy(strings(json));
                break;
            case "controls":
                element.controls(strings(json));
                break;
            case "active_descendant":
                element.activeDescendant(json.getAsString());
                break;
            case "children":
                List<Element> children = new ArrayList<>();
                each(json, child -> children.add(readElement(child.getAsJsonObject())));
                element.children(children);
                break;
            default:
                throw new IllegalArgumentException(name);
        }
    }

    private static List<String> strings(JsonElement json) {
        List<String> strings = new ArrayList<>();
        each(json, string -> strings.add(string.getAsString()));
        return strings;
    }

    private static void each(JsonElement json, Consumer<JsonElement> use) {
        json.getAsJsonArray().forEach(use);
    }
}
