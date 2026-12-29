package io.github.osc508;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Queue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A client, and a terminal at the other end of its escape sequences. */
final class Fake {
    final Client client;

    /** Other threads read it while the client writes. */
    final List<String> written = Collections.synchronizedList(new ArrayList<>());

    final List<ActionRequest> actions = new ArrayList<>();
    private final Queue<String> replies = new ArrayDeque<>();
    private boolean answers = true;

    /** The terminal has the protocol, and answers when {@link #reply} is called. */
    Fake() {
        this(true);
    }

    Fake(boolean supported) {
        client =
                new Client(
                        "test",
                        data -> {
                            written.add(data);
                            if (data.contains("\u001b[?2508$p") && supported) {
                                replies.add("\u001b[?2508;2$y");
                            }
                            if (data.contains("\u001b[c")) replies.add("\u001b[?62;22c");
                        });
        client.onAction(actions::add);
    }

    /** Asks for text actions too. */
    Fake withText() {
        client.textActions(true);
        return this;
    }

    /** A terminal that never answers by itself. */
    Fake silent() {
        answers = false;
        return this;
    }

    Fake start() {
        client.start();
        reply();
        return this;
    }

    void reply() {
        while (answers && !replies.isEmpty()) client.feed(replies.remove());
    }

    List<JsonObject> updates() {
        return messages("update");
    }

    /** Which updates are full ones, as a 1 for each that is and a 0 for each that isn't. */
    String full() {
        StringBuilder full = new StringBuilder();
        for (JsonObject update : updates()) full.append(update.has("full") ? 1 : 0);
        return full.toString();
    }

    List<JsonObject> messages(String kind) {
        List<JsonObject> found = new ArrayList<>();
        StringBuilder partial = new StringBuilder();
        Matcher matcher =
                Pattern.compile("\\x1b\\]508;t=" + kind + "([^;]*);([^\\x1b]*)")
                        .matcher(String.join("", written));
        while (matcher.find()) {
            partial.append(matcher.group(2));
            if (matcher.group(1).contains(":m=1")) continue;
            byte[] data = Base64.getDecoder().decode(partial.toString());
            JsonElement json = JsonParser.parseString(new String(data, StandardCharsets.UTF_8));
            found.add(json.getAsJsonObject());
            partial.setLength(0);
        }
        return found;
    }
}
