package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.CheckBox;
import org.fogofwarlabs.sc4j.engine.client.ui.FieldSkinUtils;
import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.WidgetSkin;
import org.jetbrains.annotations.NotNull;

/**
 * Draws the check boxes of the menus: a small square field left of the text, lit under the pointer, with an amber tick when checked; an
 * option button of a group shows a filled square instead of the tick.
 */
public final class CheckBoxSkin implements WidgetSkin<CheckBox> {
    private static final float BOX_SHARE = 0.7f;
    private static final float TEXT_GAP = 10;
    private static final float TICK_THICKNESS = 2.2f;
    private static final float MARK_INSET_SHARE = 0.28f;
    private static final float GLOW_ALPHA = 0.3f;
    private static final float HALF = 0.5f;

    private static final float TICK_LEFT_X = 0.22f;
    private static final float TICK_LEFT_Y = 0.52f;
    private static final float TICK_BOTTOM_X = 0.42f;
    private static final float TICK_BOTTOM_Y = 0.72f;
    private static final float TICK_RIGHT_X = 0.8f;
    private static final float TICK_RIGHT_Y = 0.28f;

    private final @NotNull InterfaceTextures textures;
    private final @NotNull HoverFades fades;

    /**
     * Creates a {@link CheckBoxSkin} instance.
     *
     * @param textures the interface textures
     * @param fades    the fades of the highlights
     */
    public CheckBoxSkin(@NotNull InterfaceTextures textures, @NotNull HoverFades fades) {
        this.textures = textures;
        this.fades    = fades;
    }

    /**
     * Draws the widget itself, without its children.
     *
     * @param canvas the canvas that draws, between its begin and end
     * @param theme  the theme the widget draws in
     * @param box    the widget
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    public void draw(@NotNull Canvas canvas, @NotNull Theme theme, @NotNull CheckBox box, float x, float y) {
        float scale = theme.getSize(InterfaceThemeUtils.SCALE);
        float height = box.getHeight();
        float size = Math.round(height * BOX_SHARE);
        float top = y + (height - size) * HALF;
        float fade = this.fades.getFade(box, box.isEnabled() && box.isHovered());
        int markColor = box.isEnabled() ? PaletteUtils.AMBER : PaletteUtils.TEXT_MUTED;

        FieldSkinUtils.drawBackground(canvas, theme, x, top, size, size);

        if (fade > 0) {
            canvas.drawRectangle(x, top, size, size, theme.getSize(Widget.FRAME_THICKNESS), PaletteUtils.fade(PaletteUtils.AMBER, fade));
        }

        if (box.isChecked()) {
            if (box.isOption()) {
                float inset = size * MARK_INSET_SHARE;

                canvas.fillRectangle(x + inset, top + inset, size - 2 * inset, size - 2 * inset, markColor);
            } else {
                float thickness = TICK_THICKNESS * scale;

                canvas.drawLine(x + size * TICK_LEFT_X, top + size * TICK_LEFT_Y, x + size * TICK_BOTTOM_X, top + size * TICK_BOTTOM_Y, thickness,
                                markColor);
                canvas.drawLine(x + size * TICK_BOTTOM_X, top + size * TICK_BOTTOM_Y, x + size * TICK_RIGHT_X, top + size * TICK_RIGHT_Y, thickness,
                                markColor);
            }

            DrawUtils.drawGlow(canvas, this.textures, x + size * HALF, top + size * HALF, size, size,
                               PaletteUtils.withAlpha(PaletteUtils.AMBER, GLOW_ALPHA));
        }

        float textLeft = x + size + TEXT_GAP * scale;
        int color = box.isEnabled() ? PaletteUtils.mix(PaletteUtils.TEXT, PaletteUtils.AMBER_BRIGHT, fade) : PaletteUtils.TEXT_MUTED;

        box.drawText(canvas, theme, box.getText(), textLeft, y, x + box.getWidth() - textLeft, height, color);
        FieldSkinUtils.drawOutline(canvas, theme, x, top, size, size, box.isFocused());
    }
}
