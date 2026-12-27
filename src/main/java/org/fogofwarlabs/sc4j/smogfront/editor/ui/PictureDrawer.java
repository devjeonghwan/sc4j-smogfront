package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.jetbrains.annotations.NotNull;

/**
 * Draws the picture of a palette entry into a square.
 */
@FunctionalInterface
public interface PictureDrawer {
    /**
     * Draws the picture fitted into a square.
     *
     * @param canvas the canvas
     * @param x      the left edge
     * @param y      the top edge
     * @param size   the size of the square
     */
    void draw(@NotNull Canvas canvas, float x, float y, float size);
}
