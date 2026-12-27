package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.ui.TextWidget;
import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.StyleKey;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.WidgetSkin;
import org.jetbrains.annotations.NotNull;

/**
 * Shows a one-line text that names a screen, a part of a panel or a value, at one of three levels ({@link Level}). Its look is the theme's
 * {@link #SKIN}: a title in the display font, a section in the heading font after a short amber bar, a caption in the body font in the
 * secondary text colour.
 */
public final class Heading extends TextWidget {
    /**
     * The look of headings.
     */
    public static final @NotNull StyleKey<WidgetSkin<Heading>> SKIN = StyleKey.of("smogfront-heading-skin", Heading::drawPlain);

    private static final float BAR_WIDTH = 3;
    private static final float BAR_GAP = 9;
    private static final float BAR_HEIGHT_SHARE = 0.55f;
    private static final float SHADOW_OFFSET = 1;
    private static final float TITLE_SHADOW_OFFSET = 2;
    private static final float HALF = 0.5f;

    /**
     * The level of a heading.
     */
    public enum Level {
        /**
         * The title of a screen or a popup.
         */
        TITLE,
        /**
         * The name of a part of a panel.
         */
        SECTION,
        /**
         * The name of a value or a column.
         */
        CAPTION
    }

    private static void drawPlain(@NotNull Canvas canvas, @NotNull Theme theme, @NotNull Heading heading, float x, float y) {
        float scale = theme.getSize(InterfaceThemeUtils.SCALE);
        float width = heading.getWidth();
        float height = heading.getHeight();

        switch (heading.level) {
            case TITLE -> {
                Font font = theme.get(InterfaceThemeUtils.DISPLAY_FONT);

                drawAligned(canvas, heading, font, x, y, width, height, TITLE_SHADOW_OFFSET * scale, heading.color);
            }
            case SECTION -> {
                Font font = theme.get(InterfaceThemeUtils.HEADING_FONT);
                float barHeight = height * BAR_HEIGHT_SHARE;
                float bar = BAR_WIDTH * scale;
                float gap = BAR_GAP * scale;

                canvas.fillRectangle(x, y + (height - barHeight) * HALF, bar, barHeight, heading.accent);
                drawAligned(canvas, heading, font, x + bar + gap, y, width - bar - gap, height, SHADOW_OFFSET * scale, heading.color);
            }
            case CAPTION -> drawAligned(canvas, heading, theme.get(Widget.FONT), x, y, width, height, SHADOW_OFFSET * scale,
                                        heading.color == PaletteUtils.TEXT ? PaletteUtils.TEXT_SECONDARY : heading.color);
        }
    }

    private static void drawAligned(@NotNull Canvas canvas, @NotNull Heading heading, @NotNull Font font, float x, float y, float width,
                                    float height, float shadow, int color) {
        String text = heading.getText();
        float textWidth = font.measure(text);
        float left = switch (heading.getTextAlignment()) {
            case LEFT -> x;
            case CENTER -> x + (width - textWidth) * HALF;
            case RIGHT -> x + width - textWidth;
        };

        DrawUtils.drawShadowed(canvas, font, text, left, y + (height - font.getLineHeight()) * HALF, shadow, color);
    }


    private final @NotNull Level level;

    private int color;
    private int accent;

    /**
     * Creates a {@link Heading} instance in the text colour with the amber accent.
     *
     * @param text  the text
     * @param level the level
     */
    public Heading(@NotNull String text, @NotNull Level level) {
        super(text);

        this.level = level;

        this.color  = PaletteUtils.TEXT;
        this.accent = PaletteUtils.AMBER;
    }

    /**
     * @return the level
     */
    public @NotNull Level getLevel() {
        return this.level;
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
     * @return the packed colour of the accent bar of a section
     */
    public int getAccent() {
        return this.accent;
    }


    /**
     * Draws the widget itself, without its children.
     * <p>
     * The {@link #SKIN} of the theme draws the heading.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        theme.get(SKIN).draw(canvas, theme, this, x, y);
    }
}
