package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.render.Texture;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.BoxStyle;
import org.jetbrains.annotations.NotNull;

/**
 * Draws a box of plain colours: a fill shaded darker towards the bottom, an edge, a light line along the top and an optional accent, a bar
 * along the left side or a line along the bottom.
 */
public final class FlatBox implements BoxStyle {
    private static final float SHADE_SHARE = 0.55f;
    private static final float SHADE_ALPHA = 0.35f;
    private static final int SHADE_COLOR = 0x000000FF;
    private static final int ALPHA_MASK = 0xFF;

    /**
     * Where the accent of a box lies.
     */
    public enum Accent {
        /**
         * No accent.
         */
        NONE,
        /**
         * A bar along the left side.
         */
        LEFT,
        /**
         * A line along the bottom.
         */
        BOTTOM
    }

    private final @NotNull Texture ramp;
    private final int fill;
    private final int edge;
    private final int light;

    private final @NotNull Accent accent;
    private final int accentColor;
    private final float thickness;

    /**
     * Creates a {@link FlatBox} instance.
     *
     * @param textures    the interface textures, of which the ramp shades the fill
     * @param fill        the packed fill colour
     * @param edge        the packed colour of the edge, transparent for none
     * @param light       the packed colour of the line along the top, transparent for none
     * @param accent      where the accent lies
     * @param accentColor the packed colour of the accent
     * @param thickness   the thickness of the edge and the lines; the accent bar is twice as thick
     */
    public FlatBox(@NotNull InterfaceTextures textures, int fill, int edge, int light, @NotNull Accent accent, int accentColor, float thickness) {
        this.ramp  = textures.getRamp();
        this.fill  = fill;
        this.edge  = edge;
        this.light = light;

        this.accent      = accent;
        this.accentColor = accentColor;
        this.thickness   = thickness;
    }

    /**
     * Draws the box.
     *
     * @param canvas the canvas, between its begin and end
     * @param x      the left coordinate
     * @param y      the top coordinate
     * @param width  the width
     * @param height the height
     */
    @Override
    public void draw(@NotNull Canvas canvas, float x, float y, float width, float height) {
        float shadeTop = y + height * (1 - SHADE_SHARE);

        canvas.fillRectangle(x, y, width, height, this.fill);
        canvas.drawTexture(this.ramp, x, shadeTop, width, y + height - shadeTop, PaletteUtils.withAlpha(SHADE_COLOR, SHADE_ALPHA));

        if ((this.edge & ALPHA_MASK) != 0) {
            canvas.drawRectangle(x, y, width, height, this.thickness, this.edge);
        }

        if ((this.light & ALPHA_MASK) != 0) {
            canvas.fillRectangle(x + this.thickness, y + this.thickness, width - 2 * this.thickness, this.thickness, this.light);
        }

        switch (this.accent) {
            case NONE -> {
                // No accent.
            }
            case LEFT -> canvas.fillRectangle(x, y, 2 * this.thickness, height, this.accentColor);
            case BOTTOM -> canvas.fillRectangle(x, y + height - 2 * this.thickness, width, 2 * this.thickness, this.accentColor);
        }
    }
}
