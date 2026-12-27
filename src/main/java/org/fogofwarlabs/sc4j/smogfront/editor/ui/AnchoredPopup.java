package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.input.InputEvent;
import org.fogofwarlabs.sc4j.engine.client.input.Key;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.UiLayerStack;
import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows a small panel at a point, such as an editor of one value next to the link it changes: a title, rows of widgets one under the other,
 * an optional problem line and a row of buttons. It takes all input while it shows; a press outside it or Escape closes it.
 */
public final class AnchoredPopup extends EditorLayer {
    private static final float ROW_GAP = 4;
    private static final float BUTTON_EXTRA_HEIGHT = 4;
    private static final float MINIMUM_BUTTON_WIDTH = 64;

    private final @NotNull UiLayerStack stack;
    private final @NotNull String title;
    private final @NotNull List<@NotNull Widget> rows;
    private final @NotNull List<@NotNull Float> heights;
    private final @NotNull List<@NotNull EditorButton> buttons;
    private final float popupWidth;

    private @Nullable TextLabel message;
    private @Nullable Runnable closed;

    /**
     * Creates an empty {@link AnchoredPopup} instance.
     *
     * @param skin  the skin
     * @param stack the layer stack the popup shows on
     * @param title the title, such as the name of the edited field
     * @param width the width at the interface scale 1
     */
    public AnchoredPopup(@NotNull EditorSkin skin, @NotNull UiLayerStack stack, @NotNull String title, float width) {
        super("anchored-popup", skin, true);

        this.stack      = stack;
        this.title      = title;
        this.rows       = new ArrayList<>();
        this.heights    = new ArrayList<>();
        this.buttons    = new ArrayList<>();
        this.popupWidth = skin.of(width);

        this.message = null;
        this.closed  = null;

        this.setMenuStack(stack);
    }

    /**
     * Shows a problem of the typed value, or none.
     *
     * @param problem the problem, or {@code null} for none
     */
    public void setProblem(@Nullable String problem) {
        TextLabel label = this.message;

        if (label != null) {
            label.setText(problem != null ? problem : "");
        }
    }

    /**
     * @return {@code true} always: the popup takes every press on it
     */
    @Override
    public boolean isSolid() {
        return true;
    }


    /**
     * Adds a row of the whole width.
     *
     * @param <T>    the type of the widget
     * @param widget the widget
     * @param height the height of the row
     * @return the widget
     */
    public <T extends Widget> @NotNull T addRow(@NotNull T widget, float height) {
        this.rows.add(widget);
        this.heights.add(height);
        this.add(widget);

        return widget;
    }

    /**
     * Adds a row with a number field between buttons that step the number down and up.
     *
     * @param field the number field
     * @param down  steps the number down
     * @param up    steps the number up
     * @return the field
     */
    public @NotNull EditorTextField addNumberRow(@NotNull EditorTextField field, @NotNull Runnable down, @NotNull Runnable up) {
        EditorSkin skin = this.getSkin();

        this.addRow(new StepperRow(skin, field, down, up), skin.getRowHeight() + skin.of(BUTTON_EXTRA_HEIGHT));

        return field;
    }

    /**
     * Adds the line that shows a problem of the typed value, empty at first.
     *
     * @return the line
     */
    public @NotNull TextLabel addMessage() {
        TextLabel label = this.addRow(new TextLabel(this.getSkin(), ""), this.getSkin().getRowHeight());

        label.setColor(EditorSkin.DANGER);
        this.message = label;

        return label;
    }

    /**
     * Adds a button at the right end of the button row.
     *
     * @param text    the text
     * @param action  the command
     * @param primary {@code true} for the main button, which the accent marks
     * @return the button
     */
    public @NotNull EditorButton addButton(@NotNull String text, @NotNull Runnable action, boolean primary) {
        EditorButton button = new EditorButton(this.getSkin(), text, action);

        button.setPrimary(primary);
        this.buttons.add(button);
        this.add(button);

        return button;
    }

    /**
     * Shows the popup with its top left corner at a point, moved to stay on the surface.
     *
     * @param left          the left edge on the surface
     * @param top           the top edge on the surface
     * @param surfaceWidth  the width of the surface
     * @param surfaceHeight the height of the surface
     * @param focus         the widget that gets the focus, or {@code null} for none
     */
    public void show(float left, float top, float surfaceWidth, float surfaceHeight, @Nullable Widget focus) {
        EditorSkin skin = this.getSkin();
        float padding = skin.getPadding();
        float height = padding + skin.getRowHeight() + padding;

        for (float row : this.heights) {
            height += row + skin.of(ROW_GAP);
        }

        if (!this.buttons.isEmpty()) {
            height += skin.getRowHeight() + skin.of(BUTTON_EXTRA_HEIGHT) + padding;
        }

        float x = Math.max(0, Math.min(left, surfaceWidth - this.popupWidth));
        float y = top + height > surfaceHeight ? Math.max(0, surfaceHeight - height) : top;

        this.setBounds(Math.round(x), Math.round(y), this.popupWidth, Math.round(height));
        this.placeRows();
        this.stack.push(this);

        if (focus != null) {
            this.setFocused(focus);
        }
    }

    /**
     * Closes the popup.
     */
    public void close() {
        if (this.stack.remove(this)) {
            Runnable current = this.closed;

            if (current != null) {
                current.run();
            }
        }
    }

    private void placeRows() {
        EditorSkin skin = this.getSkin();
        float padding = skin.getPadding();
        float width = this.getWidth() - 2 * padding;
        float top = padding + skin.getRowHeight();

        for (int index = 0; index < this.rows.size(); index++) {
            this.rows.get(index).setBounds(padding, top, width, this.heights.get(index));
            top += this.heights.get(index) + skin.of(ROW_GAP);
        }

        float right = this.getWidth() - padding;
        float buttonHeight = skin.getRowHeight() + skin.of(BUTTON_EXTRA_HEIGHT);

        for (int index = this.buttons.size() - 1; index >= 0; index--) {
            EditorButton button = this.buttons.get(index);
            float buttonWidth = Math.max(skin.of(MINIMUM_BUTTON_WIDTH), button.getPreferredWidth());

            button.setBounds(right - buttonWidth, top, buttonWidth, buttonHeight);
            right -= buttonWidth + skin.getGap();
        }
    }

    /**
     * Handles an input event as the editor layer does; a press outside the popup or Escape closes it.
     *
     * @param event the event
     * @return {@code true} if the layer used the event, {@code false} otherwise
     */
    @Override
    public boolean handleInput(@NotNull InputEvent event) {
        boolean inside = event.hasPosition() && this.contains(event.getX() - this.getX(), event.getY() - this.getY());

        if (event.getType() == InputEvent.Type.BUTTON_PRESSED && !inside) {
            this.close();

            return true;
        }

        if (event.getType() == InputEvent.Type.KEY_PRESSED && event.getKey() == Key.ESCAPE) {
            this.close();

            return true;
        }

        return super.handleInput(event);
    }

    /**
     * Draws the widget itself, without its children: a framed panel with the title.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        EditorSkin skin = this.getSkin();
        float padding = skin.getPadding();
        float width = this.getWidth() - 2 * padding;

        skin.drawBox(canvas, x, y, this.getWidth(), this.getHeight(), EditorSkin.BAR, EditorSkin.LINE);
        skin.drawText(canvas, this.title, x + padding, y + padding / 2, width, skin.getRowHeight(), EditorSkin.TEXT_SECONDARY);
    }
}
