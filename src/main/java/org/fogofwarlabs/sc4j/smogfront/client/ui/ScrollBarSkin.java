package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.ScrollBar;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.WidgetSkin;
import org.jetbrains.annotations.NotNull;

/**
 * Draws the scroll bars of the menus, which stand upright: a slim groove with a thumb that lights up under the pointer.
 */
public final class ScrollBarSkin implements WidgetSkin<ScrollBar> {
    private static final float THUMB_SHARE = 0.5f;
    private static final float HALF = 0.5f;

    private static final int GROOVE_COLOR = 0x0A0806E0;
    private static final int THUMB_COLOR = 0x6A5A44FF;

    private final @NotNull HoverFades fades;

    /**
     * Creates a {@link ScrollBarSkin} instance.
     *
     * @param fades the fades of the highlights
     */
    public ScrollBarSkin(@NotNull HoverFades fades) {
        this.fades = fades;
    }

    /**
     * Draws the widget itself, without its children.
     *
     * @param canvas the canvas that draws, between its begin and end
     * @param theme  the theme the widget draws in
     * @param bar    the widget
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    public void draw(@NotNull Canvas canvas, @NotNull Theme theme, @NotNull ScrollBar bar, float x, float y) {
        float fade = this.fades.getFade(bar, bar.isEnabled() && (bar.isHovered() || bar.isPressed() || bar.isFocused()));
        float width = bar.getWidth();
        float height = bar.getHeight();
        int range = bar.getMaximum() - bar.getMinimum();
        float share = range > 0 ? (float) (bar.getValue() - bar.getMinimum()) / range : 0;
        float thumb = (height - width) * share;
        float thumbWidth = width * THUMB_SHARE;
        float left = x + (width - thumbWidth) * HALF;

        canvas.fillRectangle(left, y, thumbWidth, height, GROOVE_COLOR);
        canvas.fillRectangle(left, y + thumb, thumbWidth, width, PaletteUtils.mix(THUMB_COLOR, PaletteUtils.AMBER, fade));
    }
}
