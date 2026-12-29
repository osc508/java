package io.github.osc508;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@Timeout(30)
class ClientTest {
    private static final String DEMAND = "\u001b[?508;2y";
    private static final String RESYNC = "\u001b[?508;2;1y";
    private static final String IDLE = "\u001b[?508;3y";

    private static String encode(String json) {
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private static Tree files(String... labels) {
        List<Element> options =
                Arrays.stream(labels)
                        .map(
                                label ->
                                        new Element(Role.OPTION, label)
                                                .label(label)
                                                .actions(ActionName.CLICK))
                        .collect(Collectors.toList());
        return new Tree(new Element(Role.LISTBOX, "list").label("Files").children(options))
                .focus(labels[0]);
    }

    private static Tree group(Element... children) {
        return new Tree(new Element(Role.GROUP).children(children));
    }

    private static String repeat(String text, int times) {
        return String.join("", Collections.nCopies(times, text));
    }

    private static String[] numbers(int count) {
        return IntStream.range(0, count).mapToObj(Integer::toString).toArray(String[]::new);
    }

    private static void assertJson(String expected, JsonElement actual) {
        assertEquals(JsonParser.parseString(expected), actual);
    }

    private static JsonArray nodes(Fake fake, int update) {
        return fake.updates().get(update).getAsJsonArray("nodes");
    }

    @Test
    void sendsOnlyTheQueryToATerminalWithoutTheProtocol() {
        Fake fake = new Fake(false).start();
        fake.client.feed(DEMAND);
        assertNull(fake.client.publish(files("a")));
        assertEquals(Collections.singletonList("\u001b[?2508$p\u001b[c"), fake.written);
        assertEquals(false, fake.client.supported());
        assertFalse(fake.client.wanted());
    }

    @Test
    void repeatsTheSessionKey() {
        Fake fake = new Fake().start();
        fake.written.clear();
        fake.client.feed("\u001b[?508;1;1;4;1024;10000;7;12345;54321;33333y" + DEMAND);
        fake.client.publish(files("a", "b"));
        fake.client.publish(files("a", "b").focus("b"));
        fake.client.announce("hi");
        fake.client.clear();
        // The terminal starts a session over if the mode is set again.
        fake.client.feed("\u001b[?508;1;1;4;1024;10000;7;1;2;3y" + DEMAND);
        String[] labels = numbers(9);
        for (int i = 0; i < labels.length; i++) labels[i] += repeat("x", 900);
        fake.client.publish(files(labels));
        String written = String.join("", fake.written);
        for (String start :
                Arrays.asList(
                        "t=update:f=1:k=12345.54321.33333;",
                        "t=update:k=12345.54321.33333;",
                        "t=announce:k=12345.54321.33333;",
                        "t=clear:k=12345.54321.33333\u001b\\",
                        "t=update:f=1:k=1.2.3:i=")) {
            assertTrue(written.contains(start), start);
        }
        for (String sequence : fake.written) {
            assertTrue(sequence.contains(":k=") && sequence.length() <= 4096);
        }
        // The next session has its own.
        fake.client.suspend(Duration.ZERO);
        fake.client.resume();
        fake.client.feed(DEMAND);
        fake.client.publish(files("a"));
        assertTrue(fake.written.get(fake.written.size() - 1).contains("t=update:f=1;"));
    }

    @Test
    void sendsAFullTreeOnDemandThenOnlyWhatChanged() {
        Fake fake = new Fake().withText().start();
        assertEquals("\u001b[?2508h\u001b[?2509h\u001b[?2510h", fake.written.get(1));
        fake.client.publish(files("a", "b"));
        assertTrue(fake.updates().isEmpty());

        fake.client.feed("\u001b[?508;1;1;4;1024;10000;7y" + DEMAND);
        fake.client.publish(files("a", "b"));
        fake.client.publish(files("a", "b"));
        fake.client.publish(files("a", "b").focus("b"));
        fake.client.publish(files("a", "b", "c"));
        assertEquals(3, fake.updates().size());
        assertJson(
                "{'seq':1,'full':true,'root':1,'focus':2,'name':'test','presentation':'replace',"
                        + "'region':null,'nodes':["
                        + "{'id':1,'role':'listbox','label':'Files','children':[2,3]},"
                        + "{'id':2,'role':'option','label':'a','actions':['click']},"
                        + "{'id':3,'role':'option','label':'b','actions':['click']}]}",
                fake.updates().get(0));
        assertJson("{'seq':2,'focus':3}", fake.updates().get(1));
        assertJson(
                "{'seq':3,'focus':2,'nodes':["
                        + "{'id':1,'role':'listbox','label':'Files','children':[2,3,4]},"
                        + "{'id':4,'role':'option','label':'c','actions':['click']}]}",
                fake.updates().get(2));
    }

    @Test
    void noticesAChangeToAnElementThatWasPublished() {
        Fake fake = new Fake().start();
        fake.client.feed(DEMAND);
        Tree tree = files("a", "b");
        fake.client.publish(tree);
        tree.root().children().get(1).selected(true);
        fake.client.publish(tree);
        assertJson(
                "{'seq':2,'nodes':[{'id':3,'role':'option','label':'b','actions':['click'],"
                        + "'selected':true}]}",
                fake.updates().get(1));
    }

    @ParameterizedTest
    @CsvSource({"true, 1010101111", "false, 1010101010"})
    void stopsSendingChangesIfTheTerminalKeepsLosingThem(boolean resync, String full) {
        Fake fake = new Fake().start();
        for (int turn = 0; turn < 5; turn++) {
            fake.client.feed(turn > 0 && resync ? RESYNC : DEMAND);
            fake.client.publish(files("a", "b", "c", "x" + turn));
            fake.client.publish(files("a", "b", "c", "y" + turn));
        }
        assertEquals(full, fake.full());
        fake.client.feed(IDLE);
        assertFalse(fake.client.wanted());
    }

    @Test
    void countsARepeatedDemandForOneUpdateOnce() {
        Fake fake = new Fake().start();
        fake.client.feed(DEMAND);
        fake.client.publish(files("a", "x", "y"));
        fake.client.publish(files("b", "x", "y"));
        for (int i = 0; i < 4; i++) fake.client.feed(RESYNC);
        fake.client.publish(files("a", "x", "y"));
        fake.client.publish(files("b", "x", "y"));
        assertEquals("1010", fake.full());
    }

    @Test
    void numbersTheChunksOfALongMessage() {
        Fake fake = new Fake().start();
        fake.client.feed(DEMAND);
        fake.client.publish(files(numbers(300)));
        List<String> chunks =
                fake.written.stream()
                        .filter(data -> data.contains("t=update"))
                        .collect(Collectors.toList());
        assertTrue(chunks.size() > 2);
        for (int i = 0; i < chunks.size(); i++) {
            String more = i < chunks.size() - 1 ? ":m=1;" : ";";
            assertTrue(chunks.get(i).length() <= 4096);
            assertTrue(chunks.get(i).startsWith("\u001b]508;t=update:f=1:i=1:n=" + i + more));
        }
        assertEquals(301, nodes(fake, 0).size());
    }

    @Test
    void passesOnTheActionsAnElementListed() {
        Fake fake = new Fake().withText().start();
        fake.client.feed(DEMAND);
        fake.client.publish(
                group(
                        new Element(Role.BUTTON, "go")
                                .label("Go")
                                .actions(ActionName.CLICK)
                                .customActions(new CustomAction(3, "Stage")),
                        new Element(Role.SEARCHBOX, "query")
                                .actions(ActionName.SET_VALUE, ActionName.SET_SELECTION)));
        String data =
                "abc\u001b[?508;4;0;2;1y\u001b[A\u001b[?508;4;0;2;2y"
                        + "\u001b[?508;4;0;2;12;3y\u001b[?508;4;0;2;12;4y\u001b[?508;4;0;9;1y"
                        + "\u001b]508;t=action:node=3:do=set_value;"
                        + encode("{\"value\":\"naïve\"}")
                        + "\u001b\\\u001b]508;t=action:node=3:do=set_selection;"
                        + encode("{\"anchor\":1,\"focus\":2}")
                        + "\u0007";
        for (char c : data.toCharArray()) assertFalse(fake.client.feed(String.valueOf(c)));
        assertEquals(
                Arrays.asList(
                        new ActionRequest("go", ActionName.CLICK),
                        ActionRequest.custom("go", 3),
                        ActionRequest.setValue("query", "naïve"),
                        ActionRequest.setSelection("query", new Selection(1, 2))),
                fake.actions);
    }

    @Test
    void takesBytes() {
        Fake fake = new Fake().start();
        assertTrue(fake.client.feed(DEMAND.getBytes(StandardCharsets.UTF_8)));
        assertTrue(fake.client.wanted());
        byte[] buffer = ("é" + IDLE + "é").getBytes(StandardCharsets.UTF_8);
        assertFalse(fake.client.feed(buffer));
        assertFalse(fake.client.wanted());
        assertTrue(fake.client.feed(buffer, 2, IDLE.length()));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                DEMAND,
                DEMAND + IDLE,
                "\u001b[?2508;2$y",
                "\u001b[?508;9y",
                "\u001b]508;t=x;\u001b\\",
                "\u001b]508;t=x;\u0007"
            })
    void saysThatInputWasOnlyTheProtocols(String data) {
        assertTrue(afterACutSequence().feed(data));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "",
                "j",
                "j" + DEMAND,
                DEMAND + "j",
                DEMAND + "\u001b",
                "\u001b" + DEMAND,
                "\u001b[?62;c",
                "\u001b[?2026;2$y",
                DEMAND + "\n",
                "\u001b]508;t=x;\u001b[?62;c"
            })
    void saysThatInputHadSomethingElse(String data) {
        assertFalse(afterACutSequence().feed(data));
    }

    /** A sequence that was cut short doesn't get in the way of a whole one. */
    private static Client afterACutSequence() {
        Client client = new Fake().start().client;
        client.feed("\u001b[?5");
        return client;
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "\u001b" + DEMAND,
                "\u001b[1;" + DEMAND,
                "\u001b]0;title" + DEMAND,
                "\u001b]0;title\u001b" + DEMAND,
                "\u001bO" + DEMAND
            })
    void findsAMessageAfterASequenceThatWasCutShort(String data) {
        for (String[] pieces : new String[][] {{data}, data.split("")}) {
            Fake fake = new Fake().start();
            for (String piece : pieces) fake.client.feed(piece);
            assertTrue(fake.client.wanted());
        }
    }

    @Test
    void givesUpOnASequenceThatNeverEnds() {
        Fake fake = new Fake().start();
        fake.client.feed("\u001b]508;" + repeat("x", 200_000));
        fake.client.feed("xxxxxxxxxx" + DEMAND);
        assertTrue(fake.client.wanted());
    }

    @Test
    void announcesOnlyWhileSomethingIsListening() {
        Fake fake = new Fake().start();
        fake.client.announce("Nobody");
        fake.client.feed(DEMAND);
        fake.client.announce("Copied\n2 files");
        fake.client.announce("Disk full", Priority.ASSERTIVE);
        assertEquals(2, fake.messages("announce").size());
        assertJson(
                "{'text':'Copied 2 files','priority':'polite'}", fake.messages("announce").get(0));
        assertJson("{'text':'Disk full','priority':'assertive'}", fake.messages("announce").get(1));
    }

    @Test
    void suspendsAndResumes() {
        Fake fake = new Fake().start();
        fake.client.feed(DEMAND);
        assertFalse(fake.client.suspend(Duration.ZERO));
        assertEquals("\u001b[?2508l\u001b[c", fake.written.get(2));
        fake.client.feed(DEMAND);
        assertFalse(fake.client.wanted());
        fake.reply();
        assertTrue(fake.client.drained());
        fake.client.resume();
        assertEquals("\u001b[?2508h\u001b[?2509h", fake.written.get(3));
        fake.client.feed(DEMAND);
        assertTrue(fake.client.wanted());
        fake.client.publish(files("a"));
        assertEquals("1", fake.full());
    }

    @Test
    void closeWaitsForEveryAnswerFromAnotherThread() throws Exception {
        Fake fake = new Fake().silent().start();
        fake.client.feed("\u001b[?2508;2$y");
        CompletableFuture<Boolean> closing =
                CompletableFuture.supplyAsync(() -> fake.client.close(Duration.ofSeconds(20)));
        while (fake.written.size() < 3) Thread.sleep(1);
        fake.client.feed("\u001b[?62;22c");
        Thread.sleep(50);
        assertFalse(closing.isDone());
        fake.client.feed("\u001b[?62;22c");
        assertTrue(closing.get(5, TimeUnit.SECONDS));
        assertEquals(
                Arrays.asList("\u001b[?2508h\u001b[?2509h", "\u001b[?2508l\u001b[c"),
                fake.written.subList(1, 3));
    }

    @Test
    void closeGivesUpOnATerminalThatNeverAnswers() {
        assertFalse(new Fake().silent().start().client.close(Duration.ofMillis(10)));
    }

    @Test
    void aWaitOfAnyLengthWorks() {
        for (Duration forever : new Duration[] {Duration.ofSeconds(Long.MAX_VALUE)}) {
            Fake fake = new Fake().silent().start();
            CompletableFuture<Boolean> closing =
                    CompletableFuture.supplyAsync(() -> fake.client.close(forever));
            fake.client.feed("\u001b[?62;22c");
            assertTrue(closing.join());
        }
        Fake fake = new Fake().silent().start();
        assertFalse(fake.client.close(Duration.ofSeconds(Long.MIN_VALUE)));
    }

    @Test
    void anInterruptEndsTheWaitAndIsKept() {
        Fake fake = new Fake().silent().start();
        Thread.currentThread().interrupt();
        assertFalse(fake.client.suspend(Duration.ofSeconds(20)));
        assertTrue(Thread.interrupted());
    }

    @Test
    void closesOnce() {
        Fake fake = new Fake().start();
        try (Client client = fake.client) {
            client.close(Duration.ZERO);
        }
        fake.client.close();
        assertEquals(
                Collections.singletonList("\u001b[?2508l\u001b[c"), fake.written.subList(2, 3));
        assertEquals(3, fake.written.size());
    }

    @Test
    void callbacksCanUseTheClientFromAnotherThread() {
        Fake fake = new Fake();
        AtomicBoolean finished = new AtomicBoolean();
        fake.client.onDemand(
                () -> {
                    Thread thread = new Thread(() -> fake.client.publish(files("a")));
                    thread.start();
                    try {
                        thread.join(5000);
                    } catch (InterruptedException interrupted) {
                        return;
                    }
                    finished.set(!thread.isAlive());
                });
        fake.start().client.feed(DEMAND);
        assertTrue(finished.get());
        assertEquals(1, fake.updates().size());
    }

    @Test
    void anAnswerToSomeoneElsesQuestionIsntANo() {
        Fake fake = new Fake().silent().start();
        assertNull(fake.client.supported());
        fake.client.feed("\u001b[?62;22c");
        assertEquals(false, fake.client.supported());
        fake.client.feed("\u001b[?2508;2$y");
        assertEquals(true, fake.client.supported());
        fake.client.close(Duration.ZERO);
        fake.client.feed("\u001b[?62;22c");
        assertFalse(fake.client.drained());
        fake.client.feed("\u001b[?62;22c");
        assertTrue(fake.client.drained());
    }

    @Test
    void cleansAndCutsTextAndKeepsSecrets() {
        Fake fake = new Fake().start();
        fake.client.feed(DEMAND);
        fake.client.publish(
                group(
                        new Element(Role.TEXT).label("a\u001b[31m\nb\ud800"),
                        new Element(Role.TEXT).label(repeat("é", 2000)),
                        new Element(Role.TEXT).label(repeat("👋", 300)),
                        new Element(Role.CODE).value("one\n\ttwo\r \"\\"),
                        new Element(Role.TEXTBOX)
                                .value("hunter2")
                                .secret(true)
                                .selection(new Selection(7, 7)),
                        new Element(Role.TEXTBOX).value("👋 hi").selection(new Selection(0, 99)),
                        new Element(Role.TEXTBOX).value(""),
                        new Element(Role.STATUS).value("")));
        JsonArray nodes = nodes(fake, 0);
        assertJson("{'id':2,'role':'text','label':'a [31m b\ufffd'}", nodes.get(1));
        // 1024 bytes, less 3 for the ellipsis.
        assertEquals(
                repeat("é", 510) + "…", nodes.get(2).getAsJsonObject().get("label").getAsString());
        assertEquals(
                repeat("👋", 255) + "…", nodes.get(3).getAsJsonObject().get("label").getAsString());
        assertEquals("one\n\ttwo  \"\\", nodes.get(4).getAsJsonObject().get("value").getAsString());
        assertJson("{'id':6,'role':'textbox','secret':true}", nodes.get(5));
        assertJson("{'anchor':0,'focus':4}", nodes.get(6).getAsJsonObject().get("selection"));
        assertJson("{'id':8,'role':'textbox','value':''}", nodes.get(7));
        assertJson("{'id':9,'role':'status','value':''}", nodes.get(8));
    }

    @Test
    void saysWhyATreeCantBeSent() {
        Fake fake = new Fake().start();
        fake.client.feed(DEMAND);
        Element deep = new Element(Role.TEXT);
        for (int i = 0; i < 70; i++) deep = new Element(Role.GROUP).children(deep);
        Element[] big = new Element[20];
        Arrays.fill(big, new Element(Role.CODE).value(repeat("x", 16 * 1024)));
        assertEquals(TreeError.TOO_DEEP, fake.client.publish(new Tree(deep)));
        assertEquals(TreeError.TOO_MANY_CHILDREN, fake.client.publish(files(numbers(2001))));
        assertEquals(TreeError.TOO_MANY_NODES, fake.client.publish(files(numbers(2000))));
        assertEquals(TreeError.TOO_LARGE, fake.client.publish(group(big)));
        assertTrue(fake.updates().isEmpty());
        assertNull(fake.client.publish(files("a")));
        assertEquals(1, fake.updates().size());
    }

    @Test
    void namesAnElementAfterItsPlaceIfItsKeyIsTaken() {
        Fake fake = new Fake().start();
        fake.client.feed(DEMAND);
        fake.client.publish(files("a", "b", "a"));
        fake.client.publish(files("a", "b", "a"));
        assertEquals(1, fake.updates().size());
        fake.client.feed("\u001b[?508;4;0;2;1y\u001b[?508;4;0;4;1y");
        assertEquals("a", fake.actions.get(0).key());
        assertEquals("list\0/2", fake.actions.get(1).key());
    }

    @Test
    void sendsOnlyWhatTerminalsTake() {
        Fake fake = new Fake().start();
        fake.client.feed(DEMAND);
        fake.client.publish(
                group(
                                new Element(Role.PROGRESS_BAR)
                                        .num(Double.NaN)
                                        .min(Double.NEGATIVE_INFINITY)
                                        .max(Double.POSITIVE_INFINITY)
                                        .bounds(new Bounds(-1, 2, 4, 1)),
                                new Element(Role.OPTION).pos(0).size(-3).row(-1).col(0),
                                new Element(Role.SLIDER).num(-0.5).min(-1).max(1L).step(0.1),
                                new Element(Role.GENERIC)
                                        .actions(ActionName.CUSTOM)
                                        .customActions(
                                                new CustomAction(0, "a"),
                                                new CustomAction(65536, "b"))
                                        .bounds(
                                                new Bounds(
                                                        Integer.MAX_VALUE,
                                                        Integer.MIN_VALUE,
                                                        Integer.MAX_VALUE,
                                                        Integer.MIN_VALUE)))
                        .region(new Region(4, 9)));
        assertJson("{'rows':4}", fake.updates().get(0).get("region"));
        JsonArray nodes = nodes(fake, 0);
        assertJson("{'id':2,'role':'progressbar','bounds':[0,2,3,1]}", nodes.get(1));
        assertJson("{'id':3,'role':'option','col':0}", nodes.get(2));
        assertJson("{'id':4,'role':'slider','num':-0.5,'min':-1,'max':1,'step':0.1}", nodes.get(3));
        assertJson("{'id':5,'role':'generic','bounds':[65535,0,65535,0]}", nodes.get(4));

        // More rows than a terminal can have is no region.
        fake.client.publish(new Tree(new Element(Role.GROUP)).region(new Region(65536)));
        assertTrue(fake.updates().get(1).get("region").isJsonNull());
    }

    @Test
    void writesNumbersAsJson() {
        assertEquals("0", Json.number(-0.0));
        assertEquals("42", Json.number(42));
        assertEquals("100", Json.number(100));
        assertEquals("-0.5", Json.number(-0.5));
        assertEquals("0.0001", Json.number(0.0001));
        assertEquals("123456789012", Json.number(123456789012.0));
        assertEquals("1.0E300", Json.number(1e300));
        for (double number : new double[] {1e-7, 1e21, 1e20, 0.1 + 0.2, Double.MIN_VALUE}) {
            assertEquals(number, JsonParser.parseString(Json.number(number)).getAsDouble());
        }
    }

    @Test
    void sendsTheSameInEveryLocale() {
        Locale locale = Locale.getDefault();
        try {
            // It lowers I to ı, and writes 0,5.
            Locale.setDefault(new Locale.Builder().setLanguage("tr").setRegion("TR").build());
            Fake fake = new Fake().start();
            fake.client.feed(DEMAND);
            fake.client.publish(new Tree(new Element(Role.LIST_ITEM).num(-0.5).pos(1234)));
            assertJson("{'id':1,'role':'listitem','num':-0.5,'pos':1234}", nodes(fake, 0).get(0));
        } finally {
            Locale.setDefault(locale);
        }
    }

    @Test
    void takesControlCharactersOutOfValuesFromOutside() {
        Fake fake = new Fake().withText().start();
        fake.client.feed(DEMAND);
        fake.client.publish(
                group(
                        new Element(Role.TEXTBOX).actions(ActionName.SET_VALUE),
                        new Element(Role.TEXTBOX).multiline(true).actions(ActionName.SET_VALUE)));
        String payload = encode("{\"value\":\"ls\\n\\t\\u001b[2J\\u009brm\\r\"}");
        for (int node = 2; node <= 3; node++) {
            fake.client.feed(
                    "\u001b]508;t=action:node=" + node + ":do=set_value;" + payload + "\u001b\\");
        }
        assertEquals("ls[2Jrm", fake.actions.get(0).value());
        assertEquals("ls\n\t[2Jrm", fake.actions.get(1).value());
    }

    @Test
    void forgetsTheIdsOfElementsThatAreGone() throws TreeException {
        Compiler compiler = new Compiler();
        Compiled first = compiler.compile(files("kept", "0"), 2000);
        for (int i = 1; i < 6000; i++) {
            compiler.compile(files("kept", Integer.toString(i)), 2000);
        }
        Compiled last = compiler.compile(files("kept", "0"), 2000);
        assertEquals(first.order.subList(0, 2), last.order.subList(0, 2));
        // Its old id was forgotten along the way.
        assertTrue(last.order.get(2) > 6000);
    }

    @Test
    void clearsTheTreeUntilTheNextOne() {
        String cleared = "\u001b]508;t=clear\u001b\\";
        Fake fake = new Fake().start();
        fake.client.feed(DEMAND);
        fake.client.clear(); // There's no tree yet.
        assertFalse(fake.written.contains(cleared));
        fake.client.publish(files("a", "x", "y"));
        fake.client.publish(files("b", "x", "y"));
        fake.client.feed(DEMAND); // The terminal still has the old one.
        fake.client.clear();
        fake.client.clear();
        assertEquals(1, Collections.frequency(fake.written, cleared));
        assertTrue(fake.client.wanted());
        fake.client.publish(files("b", "x", "y"));
        assertEquals("101", fake.full());
        fake.client.feed(IDLE);
        fake.client.clear(); // No one wants trees.
        fake.client.suspend(Duration.ZERO);
        fake.client.resume();
        fake.client.feed(DEMAND);
        fake.client.clear(); // A new session has none.
        assertEquals(1, Collections.frequency(fake.written, cleared));
    }

    @Test
    void convertsSelectionsBetweenStringIndexesAndCodePoints() {
        String text = "a👋b";
        assertEquals(new Selection(1, 2), Selection.fromIndexes(text, 1, 3));
        assertEquals(1, new Selection(1, 2).anchorIndex(text));
        assertEquals(3, new Selection(1, 2).focusIndex(text));
        assertEquals(new Selection(0, 3), Selection.fromIndexes(text, -1, 99));
        assertEquals(0, new Selection(-1, 99).anchorIndex(text));
        assertEquals(4, new Selection(-1, 99).focusIndex(text));
    }

    @Test
    void formatsWithoutTheFocusOfAnEmptyKey() {
        assertEquals("text", new Tree(new Element(Role.TEXT, "")).focus("").format());
    }

    @Test
    void leavesPropertiesOutAgain() {
        Element element = new Element(Role.CHECKBOX).label("a").num(1).checked(true).pos(1);
        element.label(null).num(null).checked(null).pos(null);
        assertEquals("checkbox", new Tree(element).format());
    }

    @Test
    void copiesLists() {
        List<Element> children = new ArrayList<>();
        children.add(new Element(Role.TEXT));
        Element group = new Element(Role.GROUP).children(children);
        children.clear();
        assertEquals("group\n  text", new Tree(group).format());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "",
                "{",
                "{\"a\"}",
                "{\"a\":1,}",
                "[1,]",
                "01",
                "1.",
                ".5",
                "+1",
                "tru",
                "\"a",
                "\"\n\"",
                "\"\\x\"",
                "\"\\u12g4\"",
                "\"\\u١٢٣٤\"",
                "1 2",
                "{a:1}",
                "NaN",
                "'a'"
            })
    void turnsDownWhatIsntJson(String text) {
        for (String each : new String[] {text, "{\"value\":\"a\",\"x\":" + text + "}"}) {
            Fake fake = new Fake().withText().start();
            fake.client.feed(DEMAND);
            fake.client.publish(new Tree(new Element(Role.TEXTBOX).actions(ActionName.SET_VALUE)));
            String start = "\u001b]508;t=action:node=1:do=set_value;";
            fake.client.feed(start + encode(each) + "\u001b\\");
            assertTrue(fake.actions.isEmpty(), each);
        }
    }

    @Test
    void readsAnyJson() {
        assertEquals(
                Arrays.asList("a\"\\/\b\f\n\r\té👋", -1.5e3, true, false, null, new ArrayList<>()),
                JsonReader.read(
                        " [ \"a\\\"\\\\\\/\\b\\f\\n\\r\\t\\u00e9\\uD83D\\udc4b\" , -1.5E+3,true,"
                                + "false , null,[ ]\t]\r\n"));
        assertEquals(Collections.emptyMap(), JsonReader.read("{ }"));
        assertEquals(Collections.singletonMap("a", 2.0), JsonReader.read("{\"a\":1,\"a\":2}"));
    }

    @Test
    void deepJsonDoesntUseUpTheStack() {
        Fake fake = new Fake().withText().start();
        fake.client.feed(DEMAND);
        fake.client.publish(new Tree(new Element(Role.TEXTBOX).actions(ActionName.SET_VALUE)));
        String payload = encode("{\"value\":\"a\",\"x\":" + repeat("[", 50_000));
        assertTrue(
                fake.client.feed(
                        "\u001b]508;t=action:node=1:do=set_value;" + payload + "\u001b\\"));
        assertTrue(fake.actions.isEmpty());
    }
}
