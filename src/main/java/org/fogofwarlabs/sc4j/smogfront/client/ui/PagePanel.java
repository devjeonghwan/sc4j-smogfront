package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.ui.TextWidget;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;

/**
 * Draws a panel of a page: a dark plate the backdrop shows through, and at its top a strip with its title. A panel with an empty title has no
 * strip.
 */
public final class PagePanel extends TextWidget {
    /**
     * The height of the strip with the title at the scale {@code 1}.
     */
    public static final int STRIP_HEIGHT = 38;

    private static final float TITLE_INSET = 14;
    private static final float ACCENT_WIDTH = 3;
    private static final float ACCENT_SHARE = 0.45f;
    private static final float ACCENT_GAP = 9;
    private static final float SHADOW_OFFSET = 1;
    private static final float HALF = 0.5f;

    private static final int PLATE_COLOR = 0x100E0CD2;
    private static final int STRIP_COLOR = 0x2A231CB0;
    private static final int LIGHT_COLOR = 0xFFFFFF12;

    /**
     * Creates a {@link PagePanel} instance.
     *
     * @param title the title, empty for a panel without a strip
     */
    public PagePanel(@NotNull String title) {
        super(title);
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
        float scale = theme.getSize(InterfaceThemeUtils.SCALE);
        float line = Math.max(1, Math.round(scale));
        float width = this.getWidth();
        float height = this.getHeight();

        canvas.fillRectangle(x, y, width, height, PLATE_COLOR);

        if (!this.getText().isEmpty()) {
            Font font = theme.get(InterfaceThemeUtils.NAME_FONT);
            float strip = STRIP_HEIGHT * scale;
            float accentHeight = strip * ACCENT_SHARE;
            float left = x + TITLE_INSET * scale;

            canvas.fillRectangle(x, y, width, strip, STRIP_COLOR);
            canvas.fillRectangle(x, y + strip - line, width, line, PaletteUtils.withAlpha(PaletteUtils.EDGE, HALF));
            canvas.fillRectangle(left, y + (strip - accentHeight) * HALF, ACCENT_WIDTH * scale, accentHeight, PaletteUtils.AMBER);
            DrawUtils.drawShadowed(canvas, font, this.getText(), left + (ACCENT_WIDTH + ACCENT_GAP) * scale,
                                   y + (strip - font.getLineHeight()) * HALF, SHADOW_OFFSET * scale, PaletteUtils.TEXT);
        }

        canvas.fillRectangle(x, y, width, line, LIGHT_COLOR);
        canvas.drawRectangle(x, y, width, height, line, PaletteUtils.EDGE);
    }
}
