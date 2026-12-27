package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.IntConsumer;

/**
 * Shows a row of colour swatches with a number or letter on each, such as the colours of the players; a click chooses a swatch, and the chosen
 * one is framed in the accent colour.
 */
public final class SwatchRow extends EditorWidget {
    private static final float SWATCH_SIZE = 22;
    private static final int LIGHT_TEXT = 0xFFFFFFFF;
    private static final int DARK_TEXT = 0x101010FF;
    private static final int RED_WEIGHT = 3;
    private static final int GREEN_WEIGHT = 6;
    private static final int WEIGHT_SUM = 10;
    private static final int BRIGHTNESS_LIMIT = 150;

    private final @NotNull List<@NotNull Integer> colors;
    private final @NotNull List<@NotNull String> labels;
    private final @NotNull List<@NotNull String> tooltips;
    private final @NotNull IntConsumer chosen;

    private int selection;

    /**
     * Creates a {@link SwatchRow} instance.
     *
     * @param skin      the skin
     * @param colors    the packed colours of the swatches
     * @param labels    the short text on each swatch
     * @param tooltips  the tooltip of each swatch
     * @param selection the index of the chosen swatch
     * @param chosen    takes the index of a clicked swatch
     */
    public SwatchRow(@NotNull EditorSkin skin, @NotNull List<@NotNull Integer> colors, @NotNull List<@NotNull String> labels,
                     @NotNull List<@NotNull String> tooltips, int selection, @NotNull IntConsumer chosen) {
        super(skin);

        this.colors   = List.copyOf(colors);
        this.labels   = List.copyOf(labels);
        this.tooltips = List.copyOf(tooltips);
        this.chosen   = chosen;

        this.selection = selection;
    }


    /**
     * @return the index of the chosen swatch
     */
    public int getSelection() {
        return this.selection;
    }

    /**
     * Chooses a swatch without reporting it.
     *
     * @param selection the index
     */
    public void setSelection(int selection) {
        this.selection = selection;
    }

    /**
     * @return the height the row needs
     */
    public float getPreferredHeight() {
        return this.getSkin().of(SWATCH_SIZE) + 2 * this.getSkin().getLine();
    }

    /**
     * @return {@code true} if the widget takes presses, {@code false} otherwise
     */
    @Override
    public boolean isPressable() {
        return true;
    }


    private float getStep() {
        return this.getSkin().of(SWATCH_SIZE) + this.getSkin().getGap();
    }

    private int findSwatch(float x, float y) {
        int columns = Math.max(1, (int) ((this.getWidth() + this.getSkin().getGap()) / this.getStep()));
        int index = (int) (y / this.getStep()) * columns + (int) (x / this.getStep());

        return x >= 0 && y >= 0 && index < this.colors.size() ? index : -1;
    }

    /**
     * Finds the tooltip at a point: the tooltip of the whole widget.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     * @return the tooltip, or {@code null} for none
     */
    @Override
    public @Nullable String findTooltip(float x, float y) {
        int index = this.findSwatch(x, y);

        return index >= 0 && index < this.tooltips.size() ? this.tooltips.get(index) : null;
    }

    /**
     * Called when a left press goes to the widget.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     * @return {@code true} if the press itself activates the widget (the layer reports it), {@code false} otherwise
     */
    @Override
    protected boolean onPressed(float x, float y) {
        int index = this.findSwatch(x, y);

        if (index >= 0) {
            this.selection = index;
            this.chosen.accept(index);
        }

        return false;
    }

    /**
     * Called when the press of the widget is released, on the widget or elsewhere. The widget no longer holds the press ({@link #isPressed}).
     *
     * @param x      the x relative to the widget
     * @param y      the y relative to the widget
     * @param inside {@code true} if the release lies on the widget (a press there would go to it), {@code false} if it lies elsewhere
     * @return {@code true} if a release on the widget activates it (the layer reports it), {@code false} otherwise
     */
    @Override
    protected boolean onReleased(float x, float y, boolean inside) {
        return false;
    }

    /**
     * Draws the widget itself, without its children.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        EditorSkin skin = this.getSkin();
        float size = skin.of(SWATCH_SIZE);
        float step = this.getStep();
        int columns = Math.max(1, (int) ((this.getWidth() + skin.getGap()) / step));

        for (int index = 0; index < this.colors.size(); index++) {
            float left = x + index % columns * step + skin.getLine();
            float top = y + index / columns * step + skin.getLine();
            int color = this.colors.get(index) | 0xFF;
            int brightness = (color >>> 24) * RED_WEIGHT + (color >>> 16 & 0xFF) * GREEN_WEIGHT + (color >>> 8 & 0xFF);

            canvas.fillRectangle(left, top, size, size, color);
            skin.drawFrame(canvas, left, top, size, size, skin.getLine(), index == this.selection ? EditorSkin.ACCENT : EditorSkin.LINE);

            if (index == this.selection) {
                skin.drawFrame(canvas, left - skin.getLine(), top - skin.getLine(), size + 2 * skin.getLine(), size + 2 * skin.getLine(),
                               skin.getLine(), EditorSkin.ACCENT);
            }

            if (index < this.labels.size()) {
                skin.drawCenteredText(canvas, this.labels.get(index), left, top, size, size,
                                      brightness / WEIGHT_SUM > BRIGHTNESS_LIMIT ? DARK_TEXT : LIGHT_TEXT);
            }
        }
    }
}
