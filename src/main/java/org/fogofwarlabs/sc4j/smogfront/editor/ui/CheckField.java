package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * Shows a check box with its text; a click turns it over and reports the new state.
 */
public final class CheckField extends EditorWidget {
    private static final float BOX_SIZE = 13;
    private static final float HALF = 0.5f;

    private final @NotNull String text;
    private final @NotNull Consumer<@NotNull Boolean> changed;

    private boolean checked;

    /**
     * Creates a {@link CheckField} instance.
     *
     * @param skin    the skin
     * @param text    the text
     * @param checked whether the box starts checked
     * @param changed takes the new state after a click
     */
    public CheckField(@NotNull EditorSkin skin, @NotNull String text, boolean checked, @NotNull Consumer<@NotNull Boolean> changed) {
        super(skin);

        this.text    = text;
        this.changed = changed;

        this.checked = checked;
    }


    /**
     * @return {@code true} if the box is checked, {@code false} otherwise
     */
    public boolean isChecked() {
        return this.checked;
    }

    /**
     * Sets the state without reporting it.
     *
     * @param checked {@code true} to check the box
     */
    public void setChecked(boolean checked) {
        this.checked = checked;
    }

    /**
     * @return {@code true} if the widget takes presses, {@code false} otherwise
     */
    @Override
    public boolean isPressable() {
        return true;
    }


    /**
     * Activates the widget: a released press, Enter on the focused widget or its hotkey. The box turns over and reports its state.
     *
     * @return {@code false} always: the layer reports nothing
     */
    @Override
    public boolean activate() {
        this.checked = !this.checked;
        this.changed.accept(this.checked);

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
        float size = skin.of(BOX_SIZE);
        boolean enabled = this.isEnabled();

        skin.drawCheck(canvas, x, y + (this.getHeight() - size) * HALF, size, this.checked, enabled);
        skin.drawText(canvas, this.text, x + size + skin.getPadding(), y, this.getWidth() - size - skin.getPadding(), this.getHeight(),
                      !enabled ? EditorSkin.TEXT_MUTED : this.isHovered() ? EditorSkin.TEXT : EditorSkin.TEXT_SECONDARY);
    }
}
