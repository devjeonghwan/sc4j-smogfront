package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.jetbrains.annotations.NotNull;

/**
 * Holds how far a widget that draws more than it shows is scrolled down, and draws its thin scroll bar at the right edge. The offset stays
 * between {@code 0} and the height of the content less the height shown.
 */
public final class VerticalScroll {
    private static final float MINIMUM_THUMB = 16;
    private static final float MINIMUM_WIDTH = 2;
    private static final float MARGIN = 1;

    private float offset;
    private float contentHeight;
    private float viewHeight;

    /**
     * Creates a {@link VerticalScroll} instance at the top.
     */
    public VerticalScroll() {
        this.offset        = 0;
        this.contentHeight = 0;
        this.viewHeight    = 0;
    }


    /**
     * @return the offset of the content from the top
     */
    public float getOffset() {
        return this.offset;
    }

    /**
     * Sets the sizes of the content and of the view, keeping the offset within them.
     *
     * @param contentHeight the height of the whole content
     * @param viewHeight    the height shown
     */
    public void setSizes(float contentHeight, float viewHeight) {
        this.contentHeight = contentHeight;
        this.viewHeight    = viewHeight;
        this.offset        = Math.clamp(this.offset, 0, this.getLimit());
    }

    /**
     * @return {@code true} if the content is higher than the view, {@code false} otherwise
     */
    public boolean isNeeded() {
        return this.contentHeight > this.viewHeight + 1;
    }


    private float getLimit() {
        return Math.max(0, this.contentHeight - this.viewHeight);
    }

    /**
     * Moves the content by a distance, kept within the limits.
     *
     * @param distance the distance down
     */
    public void scrollBy(float distance) {
        this.offset = Math.clamp(this.offset + distance, 0, this.getLimit());
    }

    /**
     * Scrolls so that a band of the content shows.
     *
     * @param top    the top of the band in the content
     * @param height the height of the band
     */
    public void reveal(float top, float height) {
        if (top < this.offset) {
            this.offset = top;
        } else if (top + height > this.offset + this.viewHeight) {
            this.offset = top + height - this.viewHeight;
        }

        this.offset = Math.clamp(this.offset, 0, this.getLimit());
    }

    /**
     * Draws the scroll bar at the right edge of the view when the content is higher than the view.
     *
     * @param canvas the canvas
     * @param skin   the skin
     * @param right  the right edge of the view
     * @param top    the top edge of the view
     */
    public void draw(@NotNull Canvas canvas, @NotNull EditorSkin skin, float right, float top) {
        if (!this.isNeeded()) {
            return;
        }

        float width = Math.max(MINIMUM_WIDTH, skin.getScrollBar() - skin.of(2 * MARGIN));
        float thumb = Math.max(skin.of(MINIMUM_THUMB), this.viewHeight * this.viewHeight / this.contentHeight);
        float thumbTop = top + (this.viewHeight - thumb) * this.offset / this.getLimit();

        canvas.fillRectangle(right - width - skin.of(MARGIN), thumbTop, width, thumb, EditorSkin.PRESSED);
    }
}
