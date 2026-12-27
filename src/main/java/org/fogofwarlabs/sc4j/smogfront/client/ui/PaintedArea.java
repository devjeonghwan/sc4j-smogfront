package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.fogofwarlabs.sc4j.engine.client.ui.WidgetDrawException;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * Shows what a menu paints itself, in the drawing order of the menu's widgets: over those added before it and under those added after it.
 */
public final class PaintedArea extends Widget {
    /**
     * Paints the area.
     */
    @FunctionalInterface
    public interface Painter {
        /**
         * Paints the area.
         *
         * @param canvas the canvas that draws
         * @param x      the area's left edge on the canvas
         * @param y      the area's top edge on the canvas
         * @param width  the width of the area
         * @param height the height of the area
         * @throws IOException if a picture cannot be read
         */
        void paint(@NotNull Canvas canvas, float x, float y, float width, float height) throws IOException;
    }

    private final @NotNull Painter painter;

    /**
     * Creates a {@link PaintedArea} instance.
     *
     * @param painter paints the area
     */
    public PaintedArea(@NotNull Painter painter) {
        this.painter = painter;
    }

    /**
     * Draws the widget itself, without its children.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     * @throws WidgetDrawException if a picture cannot be read
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        try {
            this.painter.paint(canvas, x, y, this.getWidth(), this.getHeight());
        } catch (IOException exception) {
            throw WidgetDrawException.create(exception, "A part of the menu cannot be drawn: {0}", exception.getMessage());
        }
    }
}
