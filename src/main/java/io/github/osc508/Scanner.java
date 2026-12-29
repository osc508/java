package io.github.osc508;

import java.util.ArrayList;
import java.util.List;

/** Finds CSI and OSC sequences in input that arrives in pieces. */
final class Scanner {
    /**
     * The longest input sequence worth keeping: a set_value with the longest value there can be,
     * escaped and in base64.
     */
    private static final int MAX_INBOUND = 6 * 16 * 1024 * 4 / 3 + 256;

    private enum State {
        /** Between sequences. */
        OUTSIDE,
        /** After an escape. */
        ESCAPE,
        CSI,
        OSC,
        /** After an escape in an OSC sequence, which ends it. */
        OSC_ESCAPE,
    }

    /** What a piece of input had in it. */
    static final class Scan {
        /** The sequences that end in the input. */
        final List<String> sequences = new ArrayList<>();

        /** Whether the input was nothing but whole sequences of the protocol's. */
        boolean own;

        /** How far the input is the protocol's own. */
        private int covered;

        /** Where the current sequence starts in the input, or -1 if it started earlier. */
        private int start = -1;
    }

    private State state = State.OUTSIDE;

    /** The start of a sequence that the input hasn't finished yet. */
    private StringBuilder partial = new StringBuilder();

    Scan scan(String data) {
        Scan scan = new Scan();
        for (int i = 0; i < data.length(); i++) {
            char c = data.charAt(i);
            if (state == State.OSC_ESCAPE && c != '\\') {
                // An escape cuts a sequence short, and may start the next.
                start(scan, i - 1);
            }
            if (c == '\u001b' && state != State.OSC) {
                start(scan, i);
                continue;
            }
            if (state == State.OUTSIDE) continue;
            if (state != State.ESCAPE || c == '[' || c == ']') partial.append(c);
            switch (state) {
                case ESCAPE:
                    state = c == '[' ? State.CSI : c == ']' ? State.OSC : State.OUTSIDE;
                    break;
                case CSI:
                    if (c < ' ' || c > '?') end(scan, i);
                    break;
                case OSC:
                    if (c == '\u0007') end(scan, i);
                    else if (c == '\u001b') state = State.OSC_ESCAPE;
                    break;
                default:
                    end(scan, i);
            }
            if (partial.length() > MAX_INBOUND) reset();
        }
        scan.own = !data.isEmpty() && scan.covered == data.length();
        return scan;
    }

    private void start(Scan scan, int at) {
        reset();
        state = State.ESCAPE;
        partial.append('\u001b');
        scan.start = at;
    }

    private void end(Scan scan, int at) {
        String sequence = partial.toString();
        reset();
        if (scan.start == scan.covered && Wire.isOwn(sequence)) scan.covered = at + 1;
        scan.sequences.add(sequence);
    }

    private void reset() {
        state = State.OUTSIDE;
        // A long message shouldn't take up memory for the rest of the session.
        if (partial.capacity() > 1024) partial = new StringBuilder();
        else partial.setLength(0);
    }
}
