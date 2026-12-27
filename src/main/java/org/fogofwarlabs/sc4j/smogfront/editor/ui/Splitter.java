package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;

import java.util.function.DoubleConsumer;

/**
 * Shows the thin grip between a dock and its neighbour; dragging it across reports how far the pointer moved since the press, so that the
 * window can change the dock's width.
 */
public final class Splitter extends EditorWidget {
    private final @NotNull DoubleConsumer dragged;

    private float pressX;
    private float lastShift;

    /**
     * Creates a {@link Splitter} instance.
     *
     * @param skin    the skin
     * @param dragged takes the distance across since the last report, right positive
     */
    public Splitter(@NotNull EditorSkin skin, @NotNull DoubleConsumer dragged) {
        super(skin);

        this.dragged = dragged;

        this.pressX    = 0;
        this.lastShift = 0;
    }


    /**
     * @return {@code true} if the widget takes presses, {@code false} otherwise
     */
    @Override
    public boolean isPressable() {
        return true;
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
        this.pressX    = x + this.getLeft();
        this.lastShift = 0;

        return false;
    }

    /**
     * Called when the pointer moves while the widget holds the press.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     */
    @Override
    protected void onDragged(float x, float y) {
        float shift = x + this.getLeft() - this.pressX;

        if (shift != this.lastShift) {
            this.dragged.accept(shift - this.lastShift);
            this.lastShift = shift;
        }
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
        int fill = this.isPressed() || this.isHovered() ? EditorSkin.PRESSED : EditorSkin.WORKSPACE;

        canvas.fillRectangle(x, y, this.getWidth(), this.getHeight(), fill);
        skin.drawLineDown(canvas, Math.round(x + (this.getWidth() - skin.getLine()) / 2), y, this.getHeight());
    }
}
