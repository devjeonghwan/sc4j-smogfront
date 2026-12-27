package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Shows a picture with a name and a value at the right, such as a kind of selected item and how many are selected. With an action the row
 * lights under the pointer and runs the action when clicked.
 */
public final class PictureRow extends EditorWidget {
    private final @NotNull PictureDrawer picture;
    private final @NotNull String text;
    private final @NotNull String value;
    private final @Nullable Runnable action;

    /**
     * Creates a {@link PictureRow} instance.
     *
     * @param skin    the skin
     * @param picture draws the picture
     * @param text    the name
     * @param value   the value at the right, empty for none
     * @param action  runs when the row is clicked, or {@code null} for a row that only shows
     */
    public PictureRow(@NotNull EditorSkin skin, @NotNull PictureDrawer picture, @NotNull String text, @NotNull String value,
                      @Nullable Runnable action) {
        super(skin);

        this.picture = picture;
        this.text    = text;
        this.value   = value;
        this.action  = action;
    }


    /**
     * @return {@code true} if the row has an action, {@code false} otherwise
     */
    @Override
    public boolean isPressable() {
        return this.action != null;
    }


    /**
     * Activates the widget: a released press, Enter on the focused widget or its hotkey. The row runs its action.
     *
     * @return {@code false} always: the layer reports nothing
     */
    @Override
    public boolean activate() {
        Runnable current = this.action;

        if (current != null) {
            current.run();
        }

        return false;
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
        float height = this.getHeight();
        float size = height - 2 * skin.getLine();
        float valueWidth = this.value.isEmpty() ? 0 : skin.measure(this.value) + skin.getPadding();
        float textLeft = x + size + skin.getPadding() * 2;

        if (this.action != null && this.isHovered()) {
            canvas.fillRectangle(x, y, this.getWidth(), height, EditorSkin.HOVER);
        }

        canvas.fillRectangle(x + skin.getLine(), y + skin.getLine(), size, size, EditorSkin.FIELD);
        this.picture.draw(canvas, x + skin.getLine(), y + skin.getLine(), size);
        skin.drawText(canvas, this.text, textLeft, y, x + this.getWidth() - textLeft - valueWidth, height, EditorSkin.TEXT);

        if (!this.value.isEmpty()) {
            skin.drawText(canvas, this.value, x + this.getWidth() - valueWidth, y, valueWidth - skin.getPadding(), height, EditorSkin.TEXT_SECONDARY);
        }
    }
}
