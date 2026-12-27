package org.fogofwarlabs.sc4j.smogfront.editor.tool;

import org.fogofwarlabs.sc4j.smogfront.editor.item.WorldArea;
import org.jetbrains.annotations.NotNull;

/**
 * Draws a tool's marks over the map in world units: frames, fills and the square handles of a location.
 */
public interface MapOverlay {
    /**
     * Draws the frame of a rectangle.
     *
     * @param area  the rectangle in world units
     * @param color the colour, packed {@code 0xRRGGBBAA}
     */
    void drawFrame(@NotNull WorldArea area, int color);

    /**
     * Fills a rectangle.
     *
     * @param area  the rectangle in world units
     * @param color the colour, packed {@code 0xRRGGBBAA}
     */
    void fill(@NotNull WorldArea area, int color);

    /**
     * Draws a square handle of a fixed size on the screen around a point.
     *
     * @param x the world x
     * @param y the world y
     */
    void drawHandle(float x, float y);
}
