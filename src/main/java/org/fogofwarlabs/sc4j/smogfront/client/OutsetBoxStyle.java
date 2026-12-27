package org.fogofwarlabs.sc4j.smogfront.client;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.BoxStyle;
import org.jetbrains.annotations.NotNull;

/**
 * Draws another box larger than the rectangle by a distance on every side: a frame the other box draws inside its edges lies around what the
 * rectangle holds.
 */
public final class OutsetBoxStyle implements BoxStyle {
    private final @NotNull BoxStyle box;
    private final float outset;

    /**
     * Creates an {@link OutsetBoxStyle} instance.
     *
     * @param box    the other box
     * @param outset the distance the other box reaches beyond the rectangle on every side
     */
    public OutsetBoxStyle(@NotNull BoxStyle box, float outset) {
        this.box    = box;
        this.outset = outset;
    }

    /**
     * Draws the box.
     * <p>
     * Draws the other box over the rectangle grown by the outset on every side.
     *
     * @param canvas the canvas, between its begin and end
     * @param x      the left coordinate
     * @param y      the top coordinate
     * @param width  the width
     * @param height the height
     */
    @Override
    public void draw(@NotNull Canvas canvas, float x, float y, float width, float height) {
        this.box.draw(canvas, x - this.outset, y - this.outset, width + 2 * this.outset, height + 2 * this.outset);
    }
}
