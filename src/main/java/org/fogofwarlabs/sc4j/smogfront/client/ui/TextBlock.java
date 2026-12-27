package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.ui.TextWidget;
import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Shows a text of several lines, broken at the width of the widget; lines below its bottom are left out.
 */
public final class TextBlock extends TextWidget {
    private static final float LINE_GAP = 4;
    private static final float SHADOW_OFFSET = 1;

    private int color;

    /**
     * Creates a {@link TextBlock} instance.
     *
     * @param text the text
     */
    public TextBlock(@NotNull String text) {
        super(text);

        this.color = PaletteUtils.TEXT;
    }

    /**
     * @return the packed text colour
     */
    public int getColor() {
        return this.color;
    }

    /**
     * Sets the text colour.
     *
     * @param color the packed text colour
     */
    public void setColor(int color) {
        this.color = color;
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
        Font font = theme.get(Widget.FONT);
        float scale = theme.getSize(InterfaceThemeUtils.SCALE);
        float step = font.getLineHeight() + LINE_GAP * scale;
        List<String> lines = TextWrapUtils.wrap(font, this.getText(), this.getWidth());

        for (int index = 0; index < lines.size() && index * step + font.getLineHeight() <= this.getHeight(); index++) {
            DrawUtils.drawShadowed(canvas, font, lines.get(index), x, y + index * step, SHADOW_OFFSET * scale, this.color);
        }
    }
}
