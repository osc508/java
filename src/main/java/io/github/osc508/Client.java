package io.github.osc508;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

/**
 * A program's side of a session.
 *
 * <p>Every method can be used from any thread. Callbacks run on the thread that called {@link
 * #feed(String)}.
 */
public final class Client implements AutoCloseable {
    /**
     * How many times the terminal can lose its place among incremental updates before the rest of
     * the session is full ones (§8.4).
     */
    private static final int RESYNCS_BEFORE_FULL = 3;

    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(1);

    private final String name;
    private final Consumer<String> write;

    /** Guards everything below. It isn't a monitor, which would hold up virtual threads. */
    private final ReentrantLock lock = new ReentrantLock();

    /** Signalled when {@link #fences} goes down. */
    private final Condition answered = lock.newCondition();

    private final Compiler compiler = new Compiler();
    private final Scanner scanner = new Scanner();
    private @Nullable Runnable onDemand;
    private @Nullable Consumer<ActionRequest> onAction;
    private boolean textActions;

    private boolean asked;
    private @Nullable Boolean supported;

    /** The terminal only seemed to say no, by answering a fence first. */
    private boolean assumed;

    /** Answers to fences that are still to come. */
    private int fences;

    private boolean suspended;
    private boolean closed;
    private Message.Capabilities limits = Message.Capabilities.LEAST;
    private volatile boolean wanted;

    /** The tree the terminal has, or null if it needs a full one. */
    private @Nullable Compiled sent;

    /** The terminal may have a tree, even if it needs a full one. */
    private boolean shown;

    /** Incremental updates since the last full one. */
    private int sinceFull;

    private int resyncs;
    private long seq;

    /** The last message's (§3.3). */
    private int group;

    /**
     * Creates a client. It sends nothing before {@link #start()}.
     *
     * @param name the program's display name
     * @param write writes to the terminal, and flushes. Each call is one or more whole sequences,
     *     and has to stay whole among the program's own output. Other output can go between calls.
     *     It's only given ASCII.
     */
    public Client(String name, Consumer<String> write) {
        this.name = Objects.requireNonNull(name, "name");
        this.write = Objects.requireNonNull(write, "write");
    }

    /**
     * Sets what to call when the terminal starts wanting trees, or needs a whole one again. Draw a
     * frame and publish its tree. Set it before {@link #start()}.
     *
     * @param onDemand what to call
     * @return this client
     */
    public Client onDemand(@Nullable Runnable onDemand) {
        lock.lock();
        try {
            this.onDemand = onDemand;
            return this;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Sets what to call when a consumer acts on an element. Without it, the terminal isn't told
     * that actions are welcome. Set it before {@link #start()}.
     *
     * @param onAction what to call
     * @return this client
     */
    public Client onAction(@Nullable Consumer<ActionRequest> onAction) {
        lock.lock();
        try {
            this.onAction = onAction;
            return this;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Says that OSC sequences in the program's input reach {@link #feed(String)}, and that its own
     * input parser doesn't take them for typing. If not, text actions aren't asked for (§9.3). Set
     * it before {@link #start()}.
     *
     * @param textActions whether to ask for text actions
     * @return this client
     */
    public Client textActions(boolean textActions) {
        lock.lock();
        try {
            this.textActions = textActions;
            return this;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Whether the terminal supports the protocol.
     *
     * @return null if the terminal hasn't answered yet
     */
    public @Nullable Boolean supported() {
        lock.lock();
        try {
            return supported;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Whether anything is reading trees. It's cheap, so check it before building one.
     *
     * @return whether to build and publish trees
     */
    public boolean wanted() {
        return wanted;
    }

    /**
     * Whether the terminal has answered everything it was asked. After {@link #suspend()} or {@link
     * #close()}, that means that nothing it sent can reach whatever reads the terminal next.
     *
     * @return whether there's nothing more to wait for
     */
    public boolean drained() {
        lock.lock();
        try {
            return fences == 0;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Asks the terminal whether it supports the protocol. The answer comes in through {@link
     * #feed(String)}, and starts the session.
     */
    public void start() {
        lock.lock();
        try {
            if (asked || closed) return;
            asked = true;
            fence(Wire.QUERY);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Takes the program's input, which can be split anywhere, and looks for the terminal's messages
     * in it.
     *
     * @param input what the program read
     * @return whether the input was nothing but whole messages of the protocol's, so that a program
     *     that passes one sequence at a time can drop those. Others are safe to skip.
     */
    public boolean feed(String input) {
        List<Runnable> callbacks = new ArrayList<>();
        Scanner.Scan scan;
        lock.lock();
        try {
            scan = scanner.scan(input);
            for (String sequence : scan.sequences) {
                Runnable callback = receive(sequence);
                if (callback != null) callbacks.add(callback);
            }
        } finally {
            lock.unlock();
        }
        // Without the lock, so that a callback can wait for another thread that uses the client.
        for (Runnable callback : callbacks) callback.run();
        return scan.own;
    }

    /**
     * Does the same as {@link #feed(String)}, for programs that read bytes.
     *
     * @param input what the program read
     * @return whether the input was nothing but whole messages of the protocol's
     */
    public boolean feed(byte[] input) {
        return feed(input, 0, input.length);
    }

    /**
     * Does the same as {@link #feed(String)}, for programs that read bytes into part of an array.
     *
     * @param input has what the program read
     * @param offset where that starts
     * @param length how many bytes were read
     * @return whether the input was nothing but whole messages of the protocol's
     */
    public boolean feed(byte[] input, int offset, int length) {
        // The protocol's messages are ASCII, so it doesn't matter what the other bytes become.
        return feed(new String(input, offset, length, StandardCharsets.ISO_8859_1));
    }

    /** Handles a sequence, and returns what to call once the lock is free. */
    private @Nullable Runnable receive(String sequence) {
        if (Wire.isDeviceAttributes(sequence)) {
            if (fences > 0) {
                fences--;
                answered.signalAll();
            }
            if (asked && supported == null) {
                assumed = true;
                supported = false;
            }
            return null;
        }
        Integer report = Wire.modeReport(sequence);
        if (report != null) {
            receiveReport(report == 1 || report == 2);
            return null;
        }
        if (!Boolean.TRUE.equals(supported) || closed || suspended) return null;
        Message message = Wire.read(sequence);
        if (message instanceof Message.Capabilities) {
            limits = (Message.Capabilities) message;
        } else if (message instanceof Message.Demand) {
            // Only a terminal that rejected an incremental update counts against them, not a
            // consumer attaching (§8.4).
            if (((Message.Demand) message).resync && wanted && sinceFull > 0) resyncs++;
            // The terminal can ask again about the same one, which counts once.
            sinceFull = 0;
            sent = null;
            wanted = true;
            return onDemand;
        } else if (message instanceof Message.Idle) {
            wanted = false;
            sent = null;
        } else if (message instanceof Message.NodeAction) {
            return act((Message.NodeAction) message);
        }
        return null;
    }

    private void receiveReport(boolean supports) {
        if (supports && Boolean.FALSE.equals(supported) && assumed) {
            // The answer that seemed to mean no was to someone else's question, so the one to this
            // client's is to come.
            supported = null;
            fences++;
        }
        assumed = false;
        if (asked && supported == null) {
            supported = supports;
            if (supports && !suspended && !closed) enable();
        }
    }

    private @Nullable Runnable act(Message.NodeAction action) {
        Consumer<ActionRequest> callback = onAction;
        Compiled.Placed placed = sent == null ? null : sent.placed.get(action.node);
        // Terminals aren't meant to send actions the element didn't list, so one that does isn't
        // listened to.
        if (callback == null || placed == null || !placed.takes(action.request)) return null;
        ActionRequest request = action.request.on(placed.key, placed.hasLines);
        return () -> callback.accept(request);
    }

    /**
     * Sends what has changed since the last tree. It does nothing if nothing has, or if no one
     * wants trees.
     *
     * @param tree what's on screen now
     * @return null, or the reason if the tree can't be sent. The terminal then still has the last
     *     one that could. It isn't thrown, because that would stop the program only for the people
     *     whose assistive technology reads the tree.
     */
    public @Nullable TreeError publish(Tree tree) {
        lock.lock();
        try {
            if (wanted) send(tree);
            return null;
        } catch (TreeException exception) {
            return exception.error;
        } finally {
            lock.unlock();
        }
    }

    private void send(Tree tree) throws TreeException {
        Compiled after = compiler.compile(tree, limits.nodes);
        String update = null;
        if (sent != null) {
            Payloads.Changes changes = Payloads.changes(sent, after, seq + 1);
            if (changes == null) return;
            if (!changes.everything && resyncs < RESYNCS_BEFORE_FULL) update = changes.update;
        }
        boolean full = update == null;
        if (update == null) update = Payloads.fullUpdate(after, name, seq + 1);
        if (Text.bytes(update) > limits.message) throw new TreeException(TreeError.TOO_LARGE);
        send(full ? "t=update:f=1" : "t=update", update);
        seq++;
        sent = after;
        shown = true;
        sinceFull = full ? 0 : sinceFull + 1;
    }

    /**
     * Says that there's no tree right now, such as on a screen the program can't describe yet (§4).
     * Consumers go back to the terminal's text, and the session goes on, so publish a tree again
     * when there is one. It does nothing if the terminal has no tree, or if no one wants trees.
     */
    public void clear() {
        lock.lock();
        try {
            if (!wanted || !shown) return;
            write.accept(Wire.clear(limits.key));
            sent = null;
            shown = false;
            sinceFull = 0;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Asks for something to be said that isn't on screen as an element, such as "Copied to
     * clipboard" (§4), once the screen reader has finished speaking. Where it is on screen, use a
     * {@link Role#STATUS} element. It does nothing if no one wants trees.
     *
     * @param text what to say
     */
    public void announce(String text) {
        announce(text, Priority.POLITE);
    }

    /**
     * Does the same as {@link #announce(String)}, and says how soon to say it.
     *
     * @param text what to say
     * @param priority how soon to say it
     */
    public void announce(String text, Priority priority) {
        lock.lock();
        try {
            if (wanted) send("t=announce", Payloads.announcement(text, priority));
        } finally {
            lock.unlock();
        }
    }

    private void send(String parameters, String payload) {
        group = (group + 1) & Integer.MAX_VALUE;
        for (String sequence : Wire.toSequences(parameters, payload, group, limits)) {
            write.accept(sequence);
        }
    }

    /**
     * Does the same as {@link #suspend(Duration)}, and waits for a second at most.
     *
     * @return whether the terminal has sent its last messages
     */
    public boolean suspend() {
        return suspend(DEFAULT_TIMEOUT);
    }

    /**
     * Ends the session before the program hands the terminal to another, such as an editor, or
     * stops itself (§6.4).
     *
     * <p>It waits until the terminal has sent its last messages for the session (§6.6). Another
     * thread has to keep passing input to {@link #feed(String)} until then. A program that reads
     * its input on this thread can pass {@link Duration#ZERO}, and then read input until {@link
     * #drained()} is true. An interrupt ends the wait early, and the thread stays interrupted.
     *
     * @param timeout how long to wait at most
     * @return whether the terminal has sent its last messages
     */
    public boolean suspend(Duration timeout) {
        lock.lock();
        try {
            if (!suspended && !closed) end();
            suspended = true;
            return drain(timeout);
        } finally {
            lock.unlock();
        }
    }

    /** Starts a session again after {@link #suspend()}. */
    public void resume() {
        lock.lock();
        try {
            if (!suspended || closed) return;
            suspended = false;
            if (Boolean.TRUE.equals(supported)) enable();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Ends the session for good, and waits for a second at most. It does nothing if the session is
     * closed already.
     */
    @Override
    public void close() {
        lock.lock();
        try {
            if (!closed) close(DEFAULT_TIMEOUT);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Ends the session for good. It waits like {@link #suspend(Duration)} does.
     *
     * @param timeout how long to wait at most
     * @return whether the terminal has sent its last messages
     */
    public boolean close(Duration timeout) {
        lock.lock();
        try {
            if (!suspended && !closed) end();
            closed = true;
            return drain(timeout);
        } finally {
            lock.unlock();
        }
    }

    private void enable() {
        boolean actions = onAction != null;
        write.accept(Wire.enable(actions, actions && textActions));
    }

    /** Resets the mode, and forgets the session, because the terminal does too. */
    private void end() {
        limits = Message.Capabilities.LEAST;
        wanted = false;
        sent = null;
        shown = false;
        sinceFull = 0;
        resyncs = 0;
        if (Boolean.TRUE.equals(supported)) fence(Wire.DISABLE);
    }

    /** Sends a message and then something that every terminal answers. */
    private void fence(String message) {
        fences++;
        write.accept(message + Wire.FENCE);
    }

    private boolean drain(Duration timeout) {
        long left;
        try {
            left = timeout.toNanos();
        } catch (ArithmeticException tooLong) {
            left = timeout.isNegative() ? 0 : Long.MAX_VALUE;
        }
        try {
            while (fences > 0 && left > 0) left = answered.awaitNanos(left);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        return fences == 0;
    }
}
