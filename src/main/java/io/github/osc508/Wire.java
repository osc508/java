package io.github.osc508;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/** The protocol's escape sequences. */
final class Wire {
    /** Asks whether the terminal supports the protocol (§6.1). */
    static final String QUERY = "\u001b[?2508$p";

    /**
     * A question every terminal answers, so that no answer to the one before it means no (§6.1),
     * and its answer to this one comes last (§6.6).
     */
    static final String FENCE = "\u001b[c";

    static final String DISABLE = "\u001b[?2508l";

    private static final String OWN = "\u001b]508;";
    private static final String END = "\u001b\\";

    private static final Pattern MODE_REPORT = Pattern.compile("\\x1b\\[\\?2508;([0-9]{1,9})\\$y");
    private static final Pattern DEVICE_ATTRIBUTES = Pattern.compile("\\x1b\\[\\?[0-9;]*c");
    private static final Pattern MESSAGE = Pattern.compile("\\x1b\\[\\?508;([0-9;]*)y");
    private static final Pattern NODE = Pattern.compile("[0-9]{1,10}");
    private static final long MAX_NODE = 0xffff_ffffL;

    private Wire() {}

    /** Starts a session. The action modes are reset by the first, so they come after it (§6.2). */
    static String enable(boolean actions, boolean textActions) {
        return "\u001b[?2508h"
                + (actions ? "\u001b[?2509h" : "")
                + (textActions ? "\u001b[?2510h" : "");
    }

    /** Says that there's no tree right now (§4). */
    static String clear(@Nullable String key) {
        return OWN + withKey("t=clear", key) + END;
    }

    /** A sequence's parameters with the session key, if there is one (§6.2). */
    private static String withKey(String parameters, @Nullable String key) {
        return key == null ? parameters : parameters + ":k=" + key;
    }

    /**
     * A message as escape sequences no longer than the terminal takes (§3.3), each with the session
     * key. {@code group} is different for each message.
     */
    static List<String> toSequences(
            String parameters, String payload, int group, Message.Capabilities limits) {
        String start = OWN + withKey(parameters, limits.key);
        String data =
                Base64.getEncoder()
                        .withoutPadding()
                        .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        String whole = start + ";" + data + END;
        if (whole.length() <= limits.chunk) return Collections.singletonList(whole);
        start += ":i=" + group + ":n=";
        int room = limits.chunk - (start + "99999:m=1;" + END).length();
        List<String> sequences = new ArrayList<>();
        for (int at = 0; at < data.length(); at += room) {
            boolean more = at + room < data.length();
            String piece = data.substring(at, more ? at + room : data.length());
            sequences.add(start + sequences.size() + (more ? ":m=1;" : ";") + piece + END);
        }
        return sequences;
    }

    /** Reads a report on DEC private mode 2508: 1 and 2 mean the terminal speaks the protocol. */
    static @Nullable Integer modeReport(String sequence) {
        Matcher matcher = MODE_REPORT.matcher(sequence);
        return matcher.matches() ? Integer.valueOf(matcher.group(1)) : null;
    }

    static boolean isDeviceAttributes(String sequence) {
        return DEVICE_ATTRIBUTES.matcher(sequence).matches();
    }

    /** Whether a sequence is the protocol's, whatever revision it's from. */
    static boolean isOwn(String sequence) {
        return sequence.startsWith(OWN)
                || MESSAGE.matcher(sequence).matches()
                || MODE_REPORT.matcher(sequence).matches();
    }

    /**
     * Reads one of the terminal's messages (§5, §9.3). Null if it isn't one that this version
     * knows.
     */
    static @Nullable Message read(String sequence) {
        if (sequence.startsWith(OWN)) return readTextAction(sequence);
        Matcher matcher = MESSAGE.matcher(sequence);
        if (!matcher.matches()) return null;
        // The kind, and then its parameters.
        String[] fields = matcher.group(1).split(";", -1);
        long[] numbers = new long[fields.length];
        for (int i = 0; i < fields.length; i++) numbers[i] = number(fields[i]);
        switch ((int) Math.min(numbers[0], Integer.MAX_VALUE)) {
            case 1:
                if (numbers.length < 6) return null;
                return new Message.Capabilities(
                        numbers[2] * 1024, numbers[3] * 1024, numbers[4], sessionKey(numbers));
            case 2:
                return new Message.Demand(numbers.length > 1 && numbers[1] == 1);
            case 3:
                return new Message.Idle();
            case 4:
                return readAction(numbers);
            default:
                return null;
        }
    }

    /** An empty parameter is 0 (§5), and none that means anything is longer than 10 digits. */
    private static long number(String digits) {
        if (digits.isEmpty()) return 0;
        return Long.parseLong(digits.substring(0, Math.min(digits.length(), 12)));
    }

    /** The key after the capabilities, if all of it is there and in range (§6.2). */
    private static @Nullable String sessionKey(long[] numbers) {
        if (numbers.length < 9) return null;
        for (int i = 6; i < 9; i++) {
            if (numbers[i] < 1 || numbers[i] > 0xffff) return null;
        }
        return numbers[6] + "." + numbers[7] + "." + numbers[8];
    }

    private static Message.@Nullable NodeAction readAction(long[] numbers) {
        if (numbers.length < 4) return null;
        // Each half of the id is 16 bits, and no node has the id 0.
        if (numbers[1] > 0xffff || numbers[2] > 0xffff || numbers[1] + numbers[2] == 0) return null;
        if (numbers[3] < 1 || numbers[3] > ActionName.CUSTOM.ordinal() + 1) return null;
        long node = numbers[1] * 0x10000 + numbers[2];
        ActionName name = ActionName.of((int) numbers[3]);
        if (name != ActionName.CUSTOM) {
            return new Message.NodeAction(node, new ActionRequest("", name));
        }
        if (numbers.length < 5 || numbers[4] < 1 || numbers[4] > 0xffff) return null;
        return new Message.NodeAction(node, ActionRequest.custom("", (int) numbers[4]));
    }

    /** Reads a text action. It has to come in one piece, as every known terminal sends it. */
    private static Message.@Nullable NodeAction readTextAction(String sequence) {
        int end = sequence.length() - (sequence.endsWith("\u0007") ? 1 : 2);
        String[] parts = sequence.substring(OWN.length(), end).split(";", 2);
        Map<String, String> pairs = new HashMap<>();
        for (String pair : parts[0].split(":")) {
            int equals = pair.indexOf('=');
            if (equals >= 0) pairs.put(pair.substring(0, equals), pair.substring(equals + 1));
        }
        if (!"action".equals(pairs.get("t"))) return null;
        String id = pairs.getOrDefault("node", "");
        if (!NODE.matcher(id).matches()) return null;
        long node = Long.parseLong(id);
        if (node == 0 || node > MAX_NODE) return null;
        // Only the first chunk and the last at once is all of them (§3.3).
        if (!pairs.getOrDefault("n", "0").equals("0") || "1".equals(pairs.get("m"))) return null;
        ActionRequest request;
        try {
            request = readRequest(pairs.getOrDefault("do", ""), parts.length > 1 ? parts[1] : "");
        } catch (IllegalArgumentException | CharacterCodingException error) {
            // Not base64, not JSON or not UTF-8.
            return null;
        }
        return request == null ? null : new Message.NodeAction(node, request);
    }

    private static @Nullable ActionRequest readRequest(String name, String payload)
            throws CharacterCodingException {
        byte[] bytes = Base64.getDecoder().decode(payload.replaceFirst("=+\\z", ""));
        // Unlike new String, a new decoder reports what isn't UTF-8.
        String json = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        Object data = JsonReader.read(json);
        if (!(data instanceof Map)) return null;
        Map<?, ?> fields = (Map<?, ?>) data;
        switch (name) {
            case "set_value":
                if (fields.get("value") instanceof String) {
                    String value = (String) fields.get("value");
                    // Half a surrogate pair isn't text.
                    if (!StandardCharsets.UTF_8.newEncoder().canEncode(value)) return null;
                    return ActionRequest.setValue("", value);
                }
                Double num = finite(fields.get("num"));
                return num == null ? null : ActionRequest.setNum("", num);
            case "set_selection":
                Integer anchor = offset(fields.get("anchor"));
                Integer focus = offset(fields.get("focus"));
                if (anchor == null || focus == null) return null;
                return ActionRequest.setSelection("", new Selection(anchor, focus));
            default:
                return null;
        }
    }

    private static @Nullable Double finite(@Nullable Object value) {
        if (!(value instanceof Double)) return null;
        Double number = (Double) value;
        return number.isInfinite() ? null : number;
    }

    /** A whole number from 0, however it's written: 2.0 is one, and 1.5 isn't (§8.6). */
    private static @Nullable Integer offset(@Nullable Object value) {
        Double number = finite(value);
        // The cast turns numbers that are too large into the largest.
        return number != null && number >= 0 && number % 1 == 0 ? (int) (double) number : null;
    }
}
