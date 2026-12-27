package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.Container;
import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Shows a panel at a side of a window: a header with the title and a button that hides the panel, and under it one content widget that fills
 * the rest. The window places and sizes the dock; a {@link Splitter} beside it changes its width.
 */
public final class Dock extends Container {
    private static final float BUTTON_INSET = 2;

    private final @NotNull EditorSkin skin;
    private final @NotNull EditorButton closeButton;

    private @NotNull String title;
    private @Nullable Widget content;

    /**
     * Creates an empty {@link Dock} instance.
     *
     * @param skin    the skin
     * @param title   the title
     * @param tooltip the tooltip of the button that hides the dock
     * @param hide    hides the dock
     */
    public Dock(@NotNull EditorSkin skin, @NotNull String title, @NotNull String tooltip, @NotNull Runnable hide) {
        this.skin        = skin;
        this.closeButton = new EditorButton(skin, "", "close", hide);

        this.title   = title;
        this.content = null;

        this.closeButton.setTooltip(tooltip);
        this.add(this.closeButton);
    }


    /**
     * Sets the title.
     *
     * @param title the title
     */
    public void setTitle(@NotNull String title) {
        this.title = title;
    }

    /**
     * Sets the content under the header, in place of the former content.
     *
     * @param content the content, or {@code null} for none
     */
    public void setContent(@Nullable Widget content) {
        Widget former = this.content;

        if (former != null) {
            this.remove(former);
        }

        this.content = content;

        if (content != null) {
            this.add(content);
        }

        this.placeContent();
    }

    /**
     * @return the content, or {@code null} for none
     */
    public @Nullable Widget getContent() {
        return this.content;
    }

    /**
     * @return {@code true} always: the dock takes every press on it
     */
    @Override
    public boolean isSolid() {
        return true;
    }


    /**
     * Called after the bounds changed: lays out the button and the content.
     */
    @Override
    protected void onBoundsChanged() {
        this.placeContent();
    }

    private void placeContent() {
        float header = this.skin.getHeaderHeight();
        float button = header - this.skin.of(2 * BUTTON_INSET);
        float padding = this.skin.getPadding();
        Widget current = this.content;

        this.closeButton.setBounds(this.getWidth() - button - this.skin.of(BUTTON_INSET), this.skin.of(BUTTON_INSET), button, button);

        if (current != null) {
            current.setBounds(padding, header + padding,
                              Math.max(0, this.getWidth() - 2 * padding), Math.max(0, this.getHeight() - header - 2 * padding));
        }
    }

    /**
     * Draws the widget itself, without its children: the panel and its header with the title.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        float header = this.skin.getHeaderHeight();

        canvas.fillRectangle(x, y, this.getWidth(), this.getHeight(), EditorSkin.PANEL);
        canvas.fillRectangle(x, y, this.getWidth(), header, EditorSkin.BAR);
        this.skin.drawLineAcross(canvas, x, y + header - this.skin.getLine(), this.getWidth());
        this.skin.drawText(canvas, this.title, x + this.skin.getPadding(), y, this.getWidth() - header - this.skin.getPadding(), header,
                           EditorSkin.TEXT);
    }
}
