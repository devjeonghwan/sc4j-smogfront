package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;

/**
 * Shows one line of text, cut to the label's width, in a colour: a caption, a hint or a heading of a group.
 */
public final class TextLabel extends EditorWidget {
    private @NotNull String text;
    private int color;
    private boolean heading;
    private boolean rightAligned;

    /**
     * Creates a {@link TextLabel} instance in the secondary text colour.
     *
     * @param skin the skin
     * @param text the text
     */
    public TextLabel(@NotNull EditorSkin skin, @NotNull String text) {
        super(skin);

        this.text         = text;
        this.color        = EditorSkin.TEXT_SECONDARY;
        this.heading      = false;
        this.rightAligned = false;
    }


    /**
     * @return the text
     */
    public @NotNull String getText() {
        return this.text;
    }

    /**
     * Sets the text.
     *
     * @param text the text
     */
    public void setText(@NotNull String text) {
        this.text = text;
    }

    /**
     * Sets the colour of the text.
     *
     * @param color the packed colour
     */
    public void setColor(int color) {
        this.color = color;
    }

    /**
     * Makes the label the heading of a group: the text colour with a line under it.
     *
     * @param heading {@code true} for a heading
     */
    public void setHeading(boolean heading) {
        this.heading = heading;
        this.color   = heading ? EditorSkin.TEXT : EditorSkin.TEXT_SECONDARY;
    }

    /**
     * Sets whether the text stands at the right edge of the label.
     *
     * @param rightAligned {@code true} for the right edge, {@code false} for the left edge
     */
    public void setRightAligned(boolean rightAligned) {
        this.rightAligned = rightAligned;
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
        EditorSkin skin = this.getSkin();

        if (this.rightAligned) {
            skin.drawRightText(canvas, this.text, x, y, this.getWidth(), this.getHeight(), this.color);
        } else {
            skin.drawText(canvas, this.text, x, y, this.getWidth(), this.getHeight(), this.color);
        }

        if (this.heading) {
            skin.drawLineAcross(canvas, x, y + this.getHeight() - skin.getLine(), this.getWidth());
        }
    }
}
