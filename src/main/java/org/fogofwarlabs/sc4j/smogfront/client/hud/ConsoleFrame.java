package org.fogofwarlabs.sc4j.smogfront.client.hud;

import org.fogofwarlabs.sc4j.engine.client.hud.HudPart;
import org.fogofwarlabs.sc4j.engine.client.hud.HudStyles;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.BoxStyle;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.smogfront.client.ui.DrawUtils;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceScale;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceTextures;
import org.jetbrains.annotations.NotNull;

/**
 * Draws the console of the game's HUD, its console plate: a shade over the map along the console's top edge, the theme's console box
 * ({@link HudStyles#CONSOLE}) over the console's bounds, and the theme's well ({@link HudThemeUtils#WELL}) around the minimap, around the
 * selection panel with the queue and around the command card, which the layout places inside the console ({@link GameHudLayout}).
 */
public final class ConsoleFrame extends Widget implements HudPart {
    private static final float SHADE_HEIGHT = 18;
    private static final int SHADE_COLOR = 0x0000008C;

    /**
     * A rectangle of a well in the coordinates of the HUD layer; an empty one shows no well.
     */
    private static final class Well {
        private float left;
        private float top;
        private float width;
        private float height;

        private Well() {
            this.left   = 0;
            this.top    = 0;
            this.width  = 0;
            this.height = 0;
        }

        private void set(float left, float top, float width, float height) {
            this.left   = left;
            this.top    = top;
            this.width  = width;
            this.height = height;
        }

        private void draw(@NotNull Canvas canvas, @NotNull BoxStyle style, float originX, float originY) {
            if (this.width > 0 && this.height > 0) {
                style.draw(canvas, originX + this.left, originY + this.top, this.width, this.height);
            }
        }
    }


    private final @NotNull Well minimap;
    private final @NotNull Well selection;
    private final @NotNull Well card;

    /**
     * Creates a {@link ConsoleFrame} instance without wells.
     */
    public ConsoleFrame() {
        this.minimap   = new Well();
        this.selection = new Well();
        this.card      = new Well();
    }

    /**
     * @return the widget that shows the part in the HUD layer, the same widget for the whole life of the part: the console itself
     */
    @Override
    public @NotNull Widget getWidget() {
        return this;
    }

    /**
     * Sets the square well of the minimap.
     *
     * @param left the left edge in the coordinates of the HUD layer
     * @param top  the top edge in the coordinates of the HUD layer
     * @param size the side, or {@code 0} for none
     */
    public void setMinimapWell(float left, float top, float size) {
        this.minimap.set(left, top, size, size);
    }

    /**
     * Sets the well of the selection panel and the queue.
     *
     * @param left   the left edge in the coordinates of the HUD layer
     * @param top    the top edge in the coordinates of the HUD layer
     * @param width  the width, or {@code 0} for none
     * @param height the height
     */
    public void setSelectionWell(float left, float top, float width, float height) {
        this.selection.set(left, top, width, height);
    }

    /**
     * Sets the square well of the command card.
     *
     * @param left the left edge in the coordinates of the HUD layer
     * @param top  the top edge in the coordinates of the HUD layer
     * @param size the side, or {@code 0} for none
     */
    public void setCardWell(float left, float top, float size) {
        this.card.set(left, top, size, size);
    }

    /**
     * Returns whether the widget takes presses of every pointer button on it; such presses do not reach what lies under its layer. The default
     * is {@code false}.
     *
     * @return {@code true} always: the console takes every press on it
     */
    @Override
    public boolean isSolid() {
        return true;
    }


    /**
     * Draws the widget itself, without its children: the shade along the top edge, the console box and the wells.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        InterfaceTextures textures = theme.find(HudThemeUtils.TEXTURES);
        BoxStyle well = theme.find(HudThemeUtils.WELL);
        float shadeHeight = InterfaceScale.of(theme).of(SHADE_HEIGHT);
        float originX = x - this.getX();
        float originY = y - this.getY();

        if (textures != null) {
            DrawUtils.drawShadeDown(canvas, textures, x, y - shadeHeight, this.getWidth(), shadeHeight, SHADE_COLOR);
        }

        theme.get(HudStyles.CONSOLE).draw(canvas, x, y, this.getWidth(), this.getHeight());

        if (well != null) {
            this.minimap.draw(canvas, well, originX, originY);
            this.selection.draw(canvas, well, originX, originY);
            this.card.draw(canvas, well, originX, originY);
        }
    }
}
