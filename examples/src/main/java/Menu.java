import io.github.osc508.ActionName;
import io.github.osc508.Bounds;
import io.github.osc508.Client;
import io.github.osc508.Element;
import io.github.osc508.Role;
import io.github.osc508.Tree;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A menu that describes itself with OSC 508, without a framework. It needs macOS or Linux. */
public final class Menu {
    private static final List<String> ITEMS =
            Arrays.asList("Apples", "Bananas", "Cherries", "Dates");

    private final Client client = new Client("menu", Menu::write);
    private int current;

    public static void main(String[] args) throws IOException, InterruptedException {
        stty("raw -echo");
        write("\u001b[?1049h");
        try {
            new Menu().run();
        } finally {
            write("\u001b[?1049l");
            stty("sane");
        }
    }

    private void run() throws IOException, InterruptedException {
        client.onDemand(this::publish);
        client.onAction(action -> current = ITEMS.indexOf(action.key()));
        client.start();
        byte[] buffer = new byte[4096];
        while (true) {
            draw();
            int length = System.in.read(buffer);
            if (length < 0) break;
            if (client.feed(buffer, 0, length)) continue;
            String key = new String(buffer, 0, length, StandardCharsets.UTF_8);
            if (key.equals("q") || key.equals("\u0003")) break;
            if (key.equals("\u001b[A")) current = Math.max(current - 1, 0);
            if (key.equals("\u001b[B")) current = Math.min(current + 1, ITEMS.size() - 1);
        }
        // This is the thread that reads the input, so it can't wait for the terminal's last
        // messages inside close.
        client.close(Duration.ZERO);
        for (int tries = 0; !client.drained() && tries < 100; tries++) {
            if (System.in.available() > 0) client.feed(buffer, 0, System.in.read(buffer));
            else Thread.sleep(10);
        }
    }

    private void draw() {
        StringBuilder screen = new StringBuilder("\u001b[H\u001b[2JFruit");
        for (int i = 0; i < ITEMS.size(); i++) {
            screen.append("\u001b[").append(i + 2).append(";3H");
            screen.append(i == current ? "\u001b[7m" : "").append(ITEMS.get(i)).append("\u001b[m");
        }
        // Without OSC 508, a screen reader follows the cursor.
        screen.append("\u001b[").append(current + 2).append(";3H");
        write(screen.toString());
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

    private static void write(String text) {
        System.out.print(text);
        System.out.flush();
    }

    /** Java can't read keys one at a time by itself. */
    private static void stty(String settings) throws IOException, InterruptedException {
        new ProcessBuilder("sh", "-c", "stty " + settings + " < /dev/tty")
                .inheritIO()
                .start()
                .waitFor();
    }
}
