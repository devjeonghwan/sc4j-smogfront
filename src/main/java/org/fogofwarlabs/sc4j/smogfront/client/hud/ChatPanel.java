package org.fogofwarlabs.sc4j.smogfront.client.hud;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.client.console.ConsoleCommandRegistry;
import org.fogofwarlabs.sc4j.engine.client.host.TextComposition;
import org.fogofwarlabs.sc4j.engine.client.hud.HudStyles;
import org.fogofwarlabs.sc4j.engine.client.hud.MessageDisplay;
import org.fogofwarlabs.sc4j.engine.client.input.InputEvent;
import org.fogofwarlabs.sc4j.engine.client.input.Key;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.smogfront.client.ui.DrawUtils;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceScale;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Shows the game's message lines and the line the person types over the map, the game's {@link MessageDisplay}.
 * <p>
 * The panel draws in the theme's font at the interface scale of the theme ({@link InterfaceScale}). The typed line stands at the bottom of
 * the panel in a dark field with a line of the faction's accent ({@link HudThemeUtils#ACCENT}) while it is open; the message lines stand
 * above its row, the newest at the bottom, each with a soft shadow on a translucent dark backing as wide as its text. A message line shows
 * fully for the shown time, then fades out over the fade time ({@link #setLineTimes}); while the typed line is open every kept line shows
 * fully. A chat line starts with the name of its sender in the sender's colour ({@link #addChatLine}). The status line stands at the top
 * right. The panel takes no press.
 * <p>
 * An open line takes every typed character and key press ({@link #handleInput}): Enter sends the line and closes it, Escape closes it. A
 * sent line that starts with {@code /} runs as a command of the registry and its reply joins the message lines; any other line goes to
 * the chat receiver.
 */
public final class ChatPanel extends Widget implements MessageDisplay {
    /**
     * The text drawn before the typed line.
     */
    public static final @NotNull String PROMPT = "> ";
    /**
     * The text between the name of a sender and the text of a chat line.
     */
    public static final @NotNull String NAME_SEPARATOR = ": ";

    private static final int ALPHA_MASK = 0xFF;
    private static final int BACKING_COLOR = 0x0E0C0A00;
    private static final int BACKING_ALPHA = 0x80;
    private static final int FIELD_COLOR = 0x0E0C0AE0;

    private static final float BACKING_PADDING = 4;
    private static final float LINE_GAP = 2;
    private static final float FIELD_WIDTH = 460;
    private static final float FIELD_PADDING = 6;
    private static final float FIELD_GAP = 6;
    private static final float ACCENT_THICKNESS = 2;
    private static final float SHADOW_OFFSET = 1;
    private static final float HALF = 2;

    private final @NotNull ConsoleCommandRegistry registry;
    private final @NotNull Consumer<@NotNull String> chat;

    private final int maximumLines;

    private final @NotNull List<@NotNull String> lines;
    private final long @NotNull [] ages;
    private final int @NotNull [] nameLengths;
    private final int @NotNull [] nameColors;

    private final @NotNull StringBuilder input;
    private final @NotNull StringBuilder typed;
    private @NotNull String composition;
    private boolean open;

    private long shownMilliseconds;
    private long fadeMilliseconds;

    private @NotNull String status;

    /**
     * Creates a {@link ChatPanel} instance without lines, with a closed typed line and message lines that stay shown.
     *
     * @param registry     the commands a sent line may run
     * @param chat         the receiver of a sent line that is no command
     * @param maximumLines the most message lines the panel keeps; older lines drop out
     * @throws IllegalArgumentException if the panel keeps no line
     */
    public ChatPanel(@NotNull ConsoleCommandRegistry registry, @NotNull Consumer<@NotNull String> chat, int maximumLines) {
        if (maximumLines < 1) {
            throw Exceptions.newIllegalArgumentException("Invalid message line count: {0}", maximumLines);
        }

        this.registry = registry;
        this.chat     = chat;

        this.maximumLines = maximumLines;

        this.lines       = new ArrayList<>(maximumLines);
        this.ages        = new long[maximumLines];
        this.nameLengths = new int[maximumLines];
        this.nameColors  = new int[maximumLines];

        this.input       = new StringBuilder();
        this.typed       = new StringBuilder();
        this.composition = "";
        this.open        = false;

        this.shownMilliseconds = 0;
        this.fadeMilliseconds  = 0;

        this.status = "";
    }

    /**
     * @return the widget that shows the part in the HUD layer, the same widget for the whole life of the part: the panel itself
     */
    @Override
    public @NotNull Widget getWidget() {
        return this;
    }

    /**
     * @return {@code true} if the typed line is open, {@code false} otherwise
     */
    public boolean isOpen() {
        return this.open;
    }

    /**
     * Sets how long a message line shows: fully for a time after it was added, then fading out over another; a shown time of {@code 0} keeps
     * the lines shown.
     *
     * @param shownMilliseconds the time a line shows fully in milliseconds, {@code 0} for always
     * @param fadeMilliseconds  the time a line then fades out over in milliseconds
     * @throws IllegalArgumentException if a time is negative
     */
    public void setLineTimes(long shownMilliseconds, long fadeMilliseconds) {
        if (shownMilliseconds < 0 || fadeMilliseconds < 0) {
            throw Exceptions.newIllegalArgumentException("Invalid message line times {0} and {1}", shownMilliseconds, fadeMilliseconds);
        }

        this.shownMilliseconds = shownMilliseconds;
        this.fadeMilliseconds  = fadeMilliseconds;
    }

    /**
     * Sets the status line.
     *
     * @param status the status line, empty for none
     */
    @Override
    public void setStatus(@NotNull String status) {
        this.status = status;
    }


    /**
     * Opens the typed line, empty.
     */
    public void open() {
        this.input.setLength(0);

        this.composition = "";
        this.open        = true;
    }

    /**
     * Closes the typed line and drops what was typed.
     */
    public void close() {
        this.input.setLength(0);

        this.composition = "";
        this.open        = false;
    }


    /**
     * Shows a message line, the oldest line making room.
     *
     * @param message the message
     */
    @Override
    public void addMessage(@NotNull String message) {
        this.addLine(message, 0, 0);
    }

    /**
     * Shows a chat line of a sender, the oldest line making room: the name of the sender in a colour of its own, then the text.
     *
     * @param name  the name of the sender
     * @param color the colour of the name, packed {@code 0xRRGGBBAA}
     * @param text  the text of the line
     */
    public void addChatLine(@NotNull String name, int color, @NotNull String text) {
        this.addLine(name + NAME_SEPARATOR + text, name.length(), color);
    }

    /**
     * Shows a notice about a side, the oldest line making room: the name of the side in a colour of its own, then the text after a space.
     *
     * @param name  the name of the side
     * @param color the colour of the name, packed {@code 0xRRGGBBAA}
     * @param text  the text of the notice
     */
    public void addSideNotice(@NotNull String name, int color, @NotNull String text) {
        this.addLine(name + ' ' + text, name.length(), color);
    }

    private void addLine(@NotNull String line, int nameLength, int nameColor) {
        if (this.lines.size() >= this.maximumLines) {
            this.lines.removeFirst();
            System.arraycopy(this.ages, 1, this.ages, 0, this.ages.length - 1);
            System.arraycopy(this.nameLengths, 1, this.nameLengths, 0, this.nameLengths.length - 1);
            System.arraycopy(this.nameColors, 1, this.nameColors, 0, this.nameColors.length - 1);
        }

        this.ages[this.lines.size()]        = 0;
        this.nameLengths[this.lines.size()] = nameLength;
        this.nameColors[this.lines.size()]  = nameColor;

        this.lines.add(line);
    }

    /**
     * Lets time pass for the lines, for example their fading.
     *
     * @param milliseconds the time since the last frame
     */
    @Override
    public void update(long milliseconds) {
        for (int index = 0; index < this.lines.size(); index++) {
            this.ages[index] = Math.min(this.ages[index] + Math.max(milliseconds, 0), this.shownMilliseconds + this.fadeMilliseconds);
        }
    }


    /**
     * Sends a line: a command line runs in the registry ({@link ConsoleCommandRegistry#runPaged}) and its reply joins the message lines; any
     * other line goes to the chat receiver.
     *
     * @param line the line
     */
    public void submit(@NotNull String line) {
        if (!ConsoleCommandRegistry.isCommand(line)) {
            this.chat.accept(line);

            return;
        }

        for (String reply : this.registry.runPaged(line)) {
            this.addMessage(reply);
        }
    }

    /**
     * Handles an input event while the typed line is open: typed characters and committed composed text join the line, a changed composition
     * shows after it, Backspace takes the last character, Enter sends a line that is not blank and closes, Escape closes. The open line takes
     * every typed character, every composition and every key that goes down.
     *
     * @param event the event
     * @return {@code true} if the line is open and takes the event, {@code false} otherwise
     */
    public boolean handleInput(@NotNull InputEvent event) {
        if (!this.open) {
            return false;
        }

        switch (event.getType()) {
            case CHARACTER_TYPED -> {
                this.input.appendCodePoint(event.getCodePoint());

                return true;
            }
            case COMPOSITION_CHANGED -> {
                TextComposition changed = event.findComposition();

                this.composition = changed != null ? changed.getText() : "";

                return true;
            }
            case COMPOSITION_COMMITTED -> {
                this.composition = "";
                this.input.append(event.getText());

                return true;
            }
            case COMPOSITION_CANCELED -> {
                this.composition = "";

                return true;
            }
            default -> {
            }
        }

        if (!event.isKeyDown()) {
            return false;
        }

        Key key = event.getKey();

        if (key == Key.BACKSPACE && !this.input.isEmpty()) {
            this.input.setLength(this.input.offsetByCodePoints(this.input.length(), -1));
        } else if (key == Key.ENTER || key == Key.KEYPAD_ENTER) {
            String line = this.input.toString();

            this.close();

            if (!line.isBlank()) {
                this.submit(line);
            }
        } else if (key == Key.ESCAPE) {
            this.close();
        }

        return true;
    }


    /**
     * Draws the widget itself, without its children: the status line at the top right, the typed line in its field at the bottom while it
     * is open, and above its row the message lines that still show, the newest lowest, a fading line in less alpha.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        InterfaceScale scale = InterfaceScale.of(theme);
        Font font = theme.get(Widget.FONT);
        int color = theme.getColor(HudStyles.MESSAGE_COLOR);
        float lineHeight = font.getLineHeight() + scale.of(LINE_GAP);
        float lineY = y + this.getHeight() - font.getLineHeight();
        float shadow = scale.of(SHADOW_OFFSET);

        DrawUtils.drawRight(canvas, font, this.status, x + this.getWidth(), y, shadow, theme.getColor(HudStyles.STATUS_COLOR));

        if (this.open) {
            float padding = scale.of(FIELD_PADDING);
            float fieldWidth = Math.min(scale.of(FIELD_WIDTH), this.getWidth());
            float fieldTop = lineY - padding;
            float fieldHeight = font.getLineHeight() + 2 * padding;
            float thickness = scale.of(ACCENT_THICKNESS);

            this.typed.setLength(0);
            this.typed.append(PROMPT).append(this.input).append(this.composition).append('_');

            canvas.fillRectangle(x, fieldTop, fieldWidth, fieldHeight, FIELD_COLOR);
            canvas.fillRectangle(x, fieldTop + fieldHeight - thickness, fieldWidth, thickness, theme.getColor(HudThemeUtils.ACCENT));
            canvas.setClip(Math.round(x), Math.round(fieldTop), Math.round(fieldWidth - padding), Math.round(fieldHeight));
            DrawUtils.drawShadowed(canvas, font, this.typed, x + padding, lineY, shadow, color);
            canvas.setClip(0, 0, -1, -1);

            lineY -= padding + scale.of(FIELD_GAP);
        }

        for (int index = this.lines.size() - 1; index >= 0; index--) {
            int alpha = this.findAlpha(this.ages[index], color & ALPHA_MASK);

            if (alpha > 0) {
                lineY -= lineHeight;

                this.drawLine(canvas, font, scale, this.lines.get(index), this.nameLengths[index], this.nameColors[index], x, lineY, color, alpha);
            }
        }
    }

    /**
     * Draws a line on its backing: its first characters, the name of a sender, in the colour of the name and the rest in the colour of the
     * messages.
     */
    private void drawLine(@NotNull Canvas canvas, @NotNull Font font, @NotNull InterfaceScale scale,
                          @NotNull CharSequence line, int nameLength, int nameColor,
                          float x, float y, int color, int alpha) {
        CharSequence name = line.subSequence(0, nameLength);
        float nameWidth = font.measure(name);
        float padding = scale.of(BACKING_PADDING);
        float shadow = scale.of(SHADOW_OFFSET);

        canvas.fillRectangle(x - padding, y - scale.of(LINE_GAP) / HALF,
                             font.measure(line) + 2 * padding, font.getLineHeight() + scale.of(LINE_GAP),
                             BACKING_COLOR | alpha * BACKING_ALPHA / ALPHA_MASK);
        DrawUtils.drawShadowed(canvas, font, name, x, y, shadow, nameColor & ~ALPHA_MASK | alpha);
        DrawUtils.drawShadowed(canvas, font, line.subSequence(nameLength, line.length()), x + nameWidth, y, shadow, color & ~ALPHA_MASK | alpha);
    }

    /**
     * Finds the alpha of a line of an age: the full alpha while the typed line is open, without line times or within the shown time, then
     * falling to {@code 0} over the fade time.
     */
    private int findAlpha(long age, int fullAlpha) {
        if (this.open || this.shownMilliseconds == 0 || age < this.shownMilliseconds) {
            return fullAlpha;
        }

        long faded = age - this.shownMilliseconds;

        return faded >= this.fadeMilliseconds ? 0 : (int) (fullAlpha * (this.fadeMilliseconds - faded) / this.fadeMilliseconds);
    }
}
