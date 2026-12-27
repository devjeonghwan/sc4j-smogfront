package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.Slider;
import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.WidgetSkin;
import org.jetbrains.annotations.NotNull;

/**
 * Draws the sliders of the menus: a groove filled in amber up to a knob that glows under the pointer. The knob stands in the middle of the
 * slider's thumb ({@link Slider#THUMB_WIDTH}), which may be wider than the knob to be easier to press.
 */
public final class SliderSkin implements WidgetSkin<Slider> {
    private static final float GROOVE_THICKNESS = 4;
    private static final float KNOB_WIDTH_SHARE = 0.5f;
    private static final float KNOB_HEIGHT_SHARE = 0.8f;
    private static final float GLOW_ALPHA = 0.45f;
    private static final float HALF = 0.5f;

    private static final int GROOVE_COLOR = 0x0A0806E0;
    private static final int KNOB_COLOR = 0xD8CDB8FF;

    private final @NotNull InterfaceTextures textures;
    private final @NotNull HoverFades fades;

    /**
     * Creates a {@link SliderSkin} instance.
     *
     * @param textures the interface textures
     * @param fades    the fades of the highlights
     */
    public SliderSkin(@NotNull InterfaceTextures textures, @NotNull HoverFades fades) {
        this.textures = textures;
        this.fades    = fades;
    }

    /**
     * Draws the widget itself, without its children.
     *
     * @param canvas the canvas that draws, between its begin and end
     * @param theme  the theme the widget draws in
     * @param slider the widget
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    public void draw(@NotNull Canvas canvas, @NotNull Theme theme, @NotNull Slider slider, float x, float y) {
        float fade = this.fades.getFade(slider, slider.isEnabled() && (slider.isHovered() || slider.isPressed() || slider.isFocused()));
        float width = slider.getWidth();
        float height = slider.getHeight();
        float frame = theme.getSize(Widget.FRAME_THICKNESS);

        float groove = GROOVE_THICKNESS * theme.getSize(InterfaceThemeUtils.SCALE);
        float grooveTop = y + (height - groove) * HALF;
        int fill = slider.isEnabled() ? PaletteUtils.AMBER : PaletteUtils.TEXT_MUTED;

        float knobWidth = height * KNOB_WIDTH_SHARE;
        float knobHeight = height * KNOB_HEIGHT_SHARE;
        float knobCenter = x + slider.getThumbOffset() + theme.getSize(Slider.THUMB_WIDTH) * HALF;
        float knobLeft = knobCenter - knobWidth * HALF;
        float knobTop = y + (height - knobHeight) * HALF;
        int knobColor = slider.isEnabled() ? PaletteUtils.mix(KNOB_COLOR, PaletteUtils.AMBER_BRIGHT, fade) : PaletteUtils.TEXT_MUTED;

        canvas.fillRectangle(x, grooveTop, width, groove, GROOVE_COLOR);
        canvas.drawRectangle(x, grooveTop, width, groove, frame, PaletteUtils.EDGE);
        canvas.fillRectangle(x, grooveTop, knobCenter - x, groove, fill);

        if (fade > 0) {
            DrawUtils.drawGlow(canvas, this.textures, knobCenter, y + height * HALF, height, height,
                               PaletteUtils.withAlpha(PaletteUtils.AMBER, GLOW_ALPHA * fade));
        }

        canvas.fillRectangle(knobLeft, knobTop, knobWidth, knobHeight, knobColor);
        canvas.drawRectangle(knobLeft, knobTop, knobWidth, knobHeight, frame, PaletteUtils.INK);
    }
}
