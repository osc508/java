# OSC 508 for Java

[OSC 508](https://osc508.github.io) is a draft escape sequence protocol that
lets a terminal program describe its interface using semantics similar to ARIA
alongside each frame it draws. OSC 508 support gives assistive technology such
as screen readers access to a semantic tree representation of the UI instead of
a grid of characters.

This library adds OSC 508 support to terminal programs written in Java, Kotlin
and other JVM languages. After each frame, give it an accessibility tree that
describes what's on screen. It sends the terminal only what changed, sends the
whole tree again when the terminal asks, and passes user actions, such as
clicks, back to the program. It needs Java 8 or later, has no dependencies, and
isn't tied to a TUI framework. It follows [draft 0.3.28 of the
spec](https://osc508.github.io/specification/0.3.28/).

With Maven:

```xml
<dependency>
  <groupId>io.github.osc508</groupId>
  <artifactId>osc508</artifactId>
  <version>0.5.1</version>
</dependency>
```

With Gradle:

```kotlin
implementation("io.github.osc508:osc508:0.5.1")
```

The protocol is a draft, so expect breaking changes in 0.x releases.

```java
import io.github.osc508.*;

Client client = new Client("myapp", text -> { // has to keep each call whole
    System.out.print(text);
    System.out.flush();
});
client.onDemand(app::redraw);
client.onAction(action -> app.post(() -> app.act(action)));
client.start();

// For everything the program reads from the terminal:
client.feed(input);

// After each frame:
if (client.wanted()) {
    Element files = new Element(Role.LISTBOX, "files")
            .label("Files")
            .children(
                    new Element(Role.OPTION, "file:Main.java")
                            .label("Main.java, modified")
                            .selected(true)
                            .pos(1)
                            .size(1)
                            .actions(ActionName.CLICK));
    TreeError error = client.publish(new Tree(files).focus("file:Main.java"));
    if (error != null) log(error.message());
}

// Before handing the terminal to another program, and before exiting:
client.suspend(); // then client.resume()
client.close();
```

There are two whole programs in [examples](examples/src/main/java):
[Menu](examples/src/main/java/Menu.java) uses nothing but Java, and
[LanternaMenu](examples/src/main/java/LanternaMenu.java) uses Lanterna. They
need macOS or Linux. To run one, in a terminal that supports OSC 508:

```sh
mvn install -DskipTests
mvn -f examples compile exec:exec@menu
mvn -f examples compile exec:exec@lanterna-menu
```

## Kotlin

The API is the same in Kotlin, which knows what can be `null`:

```kotlin
val client = Client("myapp") { print(it); System.out.flush() }
    .onDemand { app.redraw() }
    .onAction { action -> app.post { app.act(action) } }
client.start()

val files = Element(Role.LISTBOX, "files")
    .label("Files")
    .children(app.files.map { Element(Role.OPTION, it.path).label(it.name) })
client.publish(Tree(files).focus(app.current.path))?.let { log(it.message()) }
```

## Handling input

Pass everything your program reads from the terminal through `client.feed`
before you handle it yourself.

OSC 508 is two-way, so the terminal sends messages back to your program. They
arrive mixed in with key presses. The client needs to see them to know when to
send the accessibility tree, and when the user has clicked something.

`feed` takes a string or bytes. It returns `true` when the input was for the
client, so your own input handling can skip it:

```java
String input = readInput();

if (!client.feed(input)) {
    // Not an OSC 508 message, so handle it as usual.
    handleKey(input);
}
```

### With Lanterna

Lanterna reads the terminal itself, and takes the messages for typing unless you
tell it where they end. Add a `CharacterPattern` that does that, and passes each
message to the client. `Messages` in
[LanternaMenu](examples/src/main/java/LanternaMenu.java) is one that you can
copy.

## Text offsets

OSC 508 counts the caret and the selection in code points, but indexes into Java
strings count UTF-16 units. They differ after characters like emoji, so convert
them with `Selection.fromIndexes`, `anchorIndex` and `focusIndex`:

```java
new Element(Role.TEXTBOX, "search")
        .value(text)
        .selection(Selection.fromIndexes(text, caret, caret))
```

## Opening other programs and exiting

Some programs hand the terminal over to another one for a while, such as when
lazygit opens your editor to write a commit message. Tell the client before you
do that, and again when you're back:

```java
client.suspend();
openEditor();
client.resume();
```

While the client is suspended, the terminal stops showing your program's
accessibility tree and stops sending it messages. Without this, a screen reader
could keep describing your program while the editor is open, and leftover OSC
508 messages could end up in the editor as if the user had typed them.

Before your program exits, call `client.close()`, which does the same cleanup.
A `try` with the client as its resource does too.

`suspend` and `close` wait for the terminal's last messages. That's usually
instant, but can take up to a second. Another thread has to keep passing input
to `client.feed` until they've finished. If your program reads its input on the
same thread, pass `Duration.ZERO`, and then keep reading input until
`client.drained()` is `true`.
