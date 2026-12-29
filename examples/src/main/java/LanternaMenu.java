import com.googlecode.lanterna.SGR;
import com.googlecode.lanterna.TerminalPosition;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.input.CharacterPattern;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import com.googlecode.lanterna.screen.TerminalScreen;
import com.googlecode.lanterna.terminal.DefaultTerminalFactory;
import com.googlecode.lanterna.terminal.ansi.ANSITerminal;
import io.github.osc508.ActionName;
import io.github.osc508.Bounds;
import io.github.osc508.Client;
import io.github.osc508.Element;
import io.github.osc508.Role;
import io.github.osc508.Tree;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The same menu as {@link Menu}, drawn with Lanterna. */
public final class LanternaMenu {
    private static final List<String> ITEMS =
            Arrays.asList("Apples", "Bananas", "Cherries", "Dates");

    // Lanterna writes to System.out too.
    private final Client client =
            new Client(
                    "menu",
                    text -> {
                        System.out.print(text);
                        System.out.flush();
                    });
    private int current;

    public static void main(String[] args) throws IOException, InterruptedException {
        new LanternaMenu().run();
    }

    private void run() throws IOException, InterruptedException {
        // The terminal it's started in, and never a window of Lanterna's own.
        ANSITerminal terminal =
                (ANSITerminal)
                        new DefaultTerminalFactory().setForceTextTerminal(true).createTerminal();
        terminal.getInputDecoder()
                .addProfile(() -> Collections.singletonList(new Messages(client)));
        client.onDemand(this::publish);
        client.onAction(action -> current = ITEMS.indexOf(action.key()));
        try (Screen screen = new TerminalScreen(terminal)) {
            screen.startScreen();
            client.start();
            draw(screen);
            for (KeyStroke key = screen.readInput(); !quits(key); key = screen.readInput()) {
                if (key.getKeyType() == KeyType.ArrowUp) current = Math.max(current - 1, 0);
                if (key.getKeyType() == KeyType.ArrowDown) {
                    current = Math.min(current + 1, ITEMS.size() - 1);
                }
                draw(screen);
            }
            // This is the thread that reads the input, so it can't wait for the terminal's last
            // messages inside close.
            client.close(Duration.ZERO);
            for (int tries = 0; !client.drained() && tries < 100; tries++) {
                if (screen.pollInput() == null) Thread.sleep(10);
            }
        }
    }

    private static boolean quits(KeyStroke key) {
        return key.getKeyType() == KeyType.EOF
                || key.getKeyType() == KeyType.Character && key.getCharacter() == 'q';
    }

    private void draw(Screen screen) throws IOException {
        TextGraphics graphics = screen.newTextGraphics();
        graphics.putString(0, 0, "Fruit");
        for (int i = 0; i < ITEMS.size(); i++) {
            if (i == current) graphics.enableModifiers(SGR.REVERSE);
            graphics.putString(2, i + 1, ITEMS.get(i));
            graphics.clearModifiers();
        }
        // Without OSC 508, a screen reader follows the cursor.
        screen.setCursorPosition(new TerminalPosition(2, current + 1));
        screen.refresh();
        publish();
    }

    /** Describes what draw drew. */
    private void publish() {
        if (!client.wanted()) return;
        List<Element> options = new ArrayList<>();
        for (int i = 0; i < ITEMS.size(); i++) {
            String item = ITEMS.get(i);
            options.add(
                    new Element(Role.OPTION, item)
                            .label(item)
                            .selected(i == current)
                            .pos(i + 1)
                            .size(ITEMS.size())
                            .actions(ActionName.CLICK)
                            .bounds(new Bounds(2, i + 1, item.length(), 1)));
        }
        Element list = new Element(Role.LISTBOX, "fruit").label("Fruit").children(options);
        client.publish(new Tree(list).focus(ITEMS.get(current)));
    }

    /**
     * Tells Lanterna where the terminal's messages end, because it would take them for typing, and
     * passes them to a client. Each becomes a key of an unknown type.
     */
    private static final class Messages implements CharacterPattern {
        private static final String CSI = "\u001b[?";
        private static final String OSC = "\u001b]508;";

        private final Client client;

        Messages(Client client) {
            this.client = client;
        }

        @Override
        public Matching match(List<Character> input) {
            StringBuilder text = new StringBuilder();
            for (char c : input) text.append(c);
            String sequence = text.toString();
            // No key starts like either of them.
            if (CSI.startsWith(sequence) || OSC.startsWith(sequence)) return Matching.NOT_YET;
            boolean whole;
            if (sequence.startsWith(CSI)) {
                whole = sequence.charAt(sequence.length() - 1) > '?';
            } else if (sequence.startsWith(OSC)) {
                whole = sequence.endsWith("\u0007") || sequence.endsWith("\u001b\\");
            } else {
                return null;
            }
            if (!whole) return Matching.NOT_YET;
            client.feed(sequence);
            return new Matching(new KeyStroke(KeyType.Unknown));
        }
    }
}
