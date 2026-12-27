package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.input.InputEvent;
import org.fogofwarlabs.sc4j.engine.client.input.Key;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.Container;
import org.fogofwarlabs.sc4j.engine.client.ui.UiLayerStack;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows a small window over the workspace that takes all input while it shows: a header with the title, a content area the caller fills, and
 * a row of buttons at the bottom right, whose room the content leaves free from the start. Escape runs the cancel action and Enter the main
 * button when no text field takes it. The dialog keeps its size and stands at the centre of the surface.
 */
public final class EditorDialog extends EditorLayer {
    private static final float BUTTON_EXTRA_HEIGHT = 4;
    private static final float MINIMUM_BUTTON_WIDTH = 84;

    private final @NotNull UiLayerStack stack;
    private final @NotNull String title;
    private final @NotNull Container content;
    private final @NotNull List<@NotNull EditorButton> buttons;

    private @Nullable EditorButton primary;
    private @NotNull Runnable cancel;

    /**
     * Creates an {@link EditorDialog} instance of a size; it shows once {@link #show} is called.
     *
     * @param skin   the skin
     * @param stack  the layer stack the dialog shows on
     * @param title  the title
     * @param width  the width at the interface scale 1
     * @param height the height at the interface scale 1
     */
    public EditorDialog(@NotNull EditorSkin skin, @NotNull UiLayerStack stack, @NotNull String title, float width, float height) {
        super("editor-dialog", skin, true);

        this.stack   = stack;
        this.title   = title;
        this.content = new Container();
        this.buttons = new ArrayList<>();

        this.primary = null;
        this.cancel  = this::close;

        this.setPlacement(Placement.CENTERED);
        this.setMenuStack(stack);
        this.setBounds(0, 0, skin.of(width), skin.of(height));
        this.add(this.content);
    }


    /**
     * @return the area the caller fills with widgets, placed by the caller in its own coordinates
     */
    public @NotNull Container getContent() {
        return this.content;
    }

    /**
     * Sets what Escape and the closing of the dialog by the person run; the default closes the dialog.
     *
     * @param cancel the action
     */
    public void setCancelAction(@NotNull Runnable cancel) {
        this.cancel = cancel;
    }

    /**
     * @return {@code true} always: the dialog takes every press on it
     */
    @Override
    public boolean isSolid() {
        return true;
    }


    /**
     * Adds a button at the right end of the button row.
     *
     * @param text    the text
     * @param action  the command
     * @param primary {@code true} for the main button, which Enter runs and the accent marks
     * @return the button
     */
    public @NotNull EditorButton addButton(@NotNull String text, @NotNull Runnable action, boolean primary) {
        EditorButton button = new EditorButton(this.getSkin(), text, action);

        button.setPrimary(primary);
        this.buttons.add(button);
        this.add(button);

        if (primary) {
            this.primary = button;
        }

        this.placeParts();

        return button;
    }

    /**
     * Shows the dialog on its stack.
     */
    public void show() {
        this.stack.push(this);
    }

    /**
     * Closes the dialog.
     */
    public void close() {
        this.stack.remove(this);
    }

    /**
     * Called after the bounds changed: lays out the content and the buttons.
     */
    @Override
    protected void onBoundsChanged() {
        this.placeParts();
    }

    private void placeParts() {
        EditorSkin skin = this.getSkin();
        float padding = skin.getPadding() * 2;
        float header = skin.getHeaderHeight();
        float buttonHeight = skin.getRowHeight() + skin.of(BUTTON_EXTRA_HEIGHT);
        float right = this.getWidth() - padding;
        float buttonTop = this.getHeight() - padding - buttonHeight;

        for (int index = this.buttons.size() - 1; index >= 0; index--) {
            EditorButton button = this.buttons.get(index);
            float width = Math.max(skin.of(MINIMUM_BUTTON_WIDTH), button.getPreferredWidth());

            button.setBounds(right - width, buttonTop, width, buttonHeight);
            right -= width + skin.getGap() * 2;
        }

        float contentBottom = buttonTop - padding;

        this.content.setBounds(padding, header + padding, this.getWidth() - 2 * padding, Math.max(0, contentBottom - header - padding));
    }

    /**
     * Handles an input event as the editor layer does; unless a text field takes it, Escape runs the cancel action and Enter the main button.
     *
     * @param event the event
     * @return {@code true} if the layer used the event, {@code false} otherwise
     */
    @Override
    public boolean handleInput(@NotNull InputEvent event) {
        if (event.getType() == InputEvent.Type.KEY_PRESSED && !this.isTakingText()) {
            if (event.getKey() == Key.ESCAPE) {
                this.cancel.run();

                return true;
            }

            EditorButton main = this.primary;

            if ((event.getKey() == Key.ENTER || event.getKey() == Key.KEYPAD_ENTER) && main != null && main.isEnabled()) {
                main.activate();

                return true;
            }
        }

        return super.handleInput(event);
    }

    /**
     * Draws the widget itself, without its children: a dark veil over the surface, the panel and its header with the title.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        EditorSkin skin = this.getSkin();
        float header = skin.getHeaderHeight();

        canvas.fillRectangle(0, 0, this.getSurfaceWidth(), this.getSurfaceHeight(), EditorSkin.BACKDROP);
        skin.drawBox(canvas, x, y, this.getWidth(), this.getHeight(), EditorSkin.PANEL, EditorSkin.LINE);
        canvas.fillRectangle(x + skin.getLine(), y + skin.getLine(), this.getWidth() - 2 * skin.getLine(), header - skin.getLine(), EditorSkin.BAR);
        skin.drawLineAcross(canvas, x, y + header, this.getWidth());
        skin.drawText(canvas, this.title, x + skin.getPadding() * 2, y, this.getWidth() - 4 * skin.getPadding(), header, EditorSkin.TEXT);
    }
}
