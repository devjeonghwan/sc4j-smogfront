package org.fogofwarlabs.sc4j.smogfront.client.net;

import org.fogofwarlabs.sc4j.engine.client.ui.ChatLogBox;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Keeps the last lines of a chat apart from the log box that shows them, so that the box of a new layer shows them again.
 */
public final class ChatRecord {
    /**
     * The most lines a record keeps.
     */
    public static final int MAXIMUM_LINES = 200;

    /**
     * Holds a line and its colour.
     */
    private static final class Line {
        private final @NotNull String text;
        private final int color;

        private Line(@NotNull String text, int color) {
            this.text  = text;
            this.color = color;
        }
    }

    private final @NotNull Deque<@NotNull Line> lines;

    private @Nullable ChatLogBox box;

    /**
     * Creates a {@link ChatRecord} instance without lines.
     */
    public ChatRecord() {
        this.lines = new ArrayDeque<>();

        this.box = null;
    }

    /**
     * @return {@code true} if the record has no line, {@code false} otherwise
     */
    public boolean isEmpty() {
        return this.lines.isEmpty();
    }


    /**
     * Creates a {@link ChatLogBox} instance that shows the kept lines and each line added later. A box created before gets no further lines.
     *
     * @return the created {@link ChatLogBox} instance
     */
    public @NotNull ChatLogBox createBox() {
        ChatLogBox created = new ChatLogBox(MAXIMUM_LINES);

        for (Line line : this.lines) {
            created.addLine(line.text, line.color);
        }

        this.box = created;

        return created;
    }

    /**
     * Adds a line.
     *
     * @param text  the text
     * @param color the packed colour
     */
    public void add(@NotNull String text, int color) {
        ChatLogBox shown = this.box;

        if (this.lines.size() == MAXIMUM_LINES) {
            this.lines.removeFirst();
        }

        this.lines.addLast(new Line(text, color));

        if (shown != null) {
            shown.addLine(text, color);
        }
    }
}
