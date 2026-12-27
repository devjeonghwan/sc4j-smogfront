package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.BooleanSupplier;

/**
 * Shows a flat button with a text, an icon or both. A released press on it runs its command; a button marked as the main one of a dialog shows
 * in the accent colour; a button may show whether a switch is on.
 */
public final class EditorButton extends EditorWidget {
    private static final float HALF = 0.5f;

    private final @NotNull String text;
    private final @Nullable String icon;
    private final @NotNull Runnable action;

    private boolean primary;
    private @Nullable BooleanSupplier active;

    /**
     * Creates an {@link EditorButton} instance with a text.
     *
     * @param skin   the skin
     * @param text   the text
     * @param action the command
     */
    public EditorButton(@NotNull EditorSkin skin, @NotNull String text, @NotNull Runnable action) {
        this(skin, text, null, action);
    }

    /**
     * Creates an {@link EditorButton} instance with a text and an icon; an empty text gives an icon button.
     *
     * @param skin   the skin
     * @param text   the text, empty for an icon button
     * @param icon   the name of the icon, or {@code null} for none
     * @param action the command
     */
    public EditorButton(@NotNull EditorSkin skin, @NotNull String text, @Nullable String icon, @NotNull Runnable action) {
        super(skin);

        this.text   = text;
        this.icon   = icon;
        this.action = action;

        this.primary = false;
        this.active  = null;
    }


    /**
     * Marks the button as the main one of its dialog, drawn in the accent colour.
     *
     * @param primary {@code true} for the main button
     */
    public void setPrimary(boolean primary) {
        this.primary = primary;
    }

    /**
     * Makes the button show whether a switch is on.
     *
     * @param active whether the switch is on, or {@code null} for a plain button
     */
    public void setActive(@Nullable BooleanSupplier active) {
        this.active = active;
    }

    /**
     * @return the width the button needs for its text and icon
     */
    public float getPreferredWidth() {
        EditorSkin skin = this.getSkin();
        float width = 2 * skin.getPadding();

        if (this.icon != null) {
            width += skin.getIconSize();
        }

        if (!this.text.isEmpty()) {
            width += skin.measure(this.text) + (this.icon != null ? skin.getGap() : 0) + 2 * skin.getPadding();
        }

        return Math.round(width);
    }

    /**
     * @return {@code true} if the widget takes presses, {@code false} otherwise
     */
    @Override
    public boolean isPressable() {
        return true;
    }


    /**
     * Activates the widget: a released press, Enter on the focused widget or its hotkey. The button runs its command.
     *
     * @return {@code false} always: the layer reports nothing
     */
    @Override
    public boolean activate() {
        this.action.run();

        return false;
    }

    /**
     * Draws the widget itself, without its children: a framed fill, lighter under the pointer and darker while pressed, then the icon and
     * the text centred.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        EditorSkin skin = this.getSkin();
        float width = this.getWidth();
        float height = this.getHeight();
        boolean enabled = this.isEnabled();
        BooleanSupplier switchOn = this.active;
        boolean on = switchOn != null && switchOn.getAsBoolean();
        int fill = this.isPressed() ? EditorSkin.PRESSED
                                    : this.isHovered() && enabled ? EditorSkin.HOVER : on ? EditorSkin.ACCENT_FILL : EditorSkin.BAR;
        int frame = this.primary && enabled || on ? EditorSkin.ACCENT : EditorSkin.LINE;
        int color = !enabled ? EditorSkin.TEXT_MUTED : on ? EditorSkin.ACCENT : EditorSkin.TEXT;

        if (this.text.isEmpty() && !on && !this.isHovered() && !this.isPressed()) {
            fill  = 0;
            frame = 0;
        }

        if (fill != 0) {
            skin.drawBox(canvas, x, y, width, height, fill, frame);
        }

        float iconSize = Math.min(skin.getIconSize(), height - 2);
        float contentWidth = this.getPreferredWidth() - 2 * skin.getPadding();
        float left = Math.round(x + Math.max(skin.getPadding(), (width - contentWidth) * HALF));

        if (this.icon != null) {
            float iconLeft = this.text.isEmpty() ? x + (width - iconSize) * HALF : left;

            skin.drawIcon(canvas, this.icon, iconLeft, y + (height - iconSize) * HALF, iconSize, color);
            left += iconSize + skin.getGap();
        }

        if (!this.text.isEmpty()) {
            if (this.icon == null) {
                skin.drawCenteredText(canvas, this.text, x + skin.getPadding(), y, width - 2 * skin.getPadding(), height, color);
            } else {
                skin.drawText(canvas, this.text, left, y, x + width - left - skin.getPadding(), height, color);
            }
        }
    }
}
