package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.input.InputEvent;
import org.fogofwarlabs.sc4j.engine.client.input.Key;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.UiLayerStack;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

/**
 * Shows a list of {@link MenuItem}s over everything, at a point: the menus of the menu bar, the context menus of the map and of lists, and the
 * lists of choices of the property fields. A click on an enabled entry runs it and closes the menu; a click outside, Escape or a second menu
 * closes it. The up and down keys move the highlight and Enter runs the highlighted entry.
 * <p>
 * A press or a move outside the menu also goes to an owner ({@link #setOutsideHandler}), such as the menu bar, which then opens another menu.
 */
public final class PopupMenu extends EditorLayer {
    private static final float MINIMUM_WIDTH = 160;
    private static final float ICON_COLUMN = 26;
    private static final float CHECK_SIZE = 12;
    private static final float SEPARATOR_HEIGHT = 7;
    private static final float HALF = 0.5f;

    /**
     * Shows a menu at a point with nothing to call when it closes.
     *
     * @param skin          the skin
     * @param stack         the layer stack the menu shows on
     * @param items         the entries
     * @param x             the left edge on the surface
     * @param y             the top edge on the surface
     * @param surfaceWidth  the width of the surface
     * @param surfaceHeight the height of the surface
     * @return the shown menu
     */
    public static @NotNull PopupMenu show(@NotNull EditorSkin skin, @NotNull UiLayerStack stack, @NotNull List<@NotNull MenuItem> items,
                                          float x, float y, float surfaceWidth, float surfaceHeight) {
        return show(skin, stack, items, x, y, surfaceWidth, surfaceHeight, () -> {
        });
    }

    /**
     * Shows a menu with its top left corner at a point, moved so that it stays on the surface.
     *
     * @param skin          the skin
     * @param stack         the layer stack the menu shows on
     * @param items         the entries
     * @param x             the left edge on the surface
     * @param y             the top edge on the surface
     * @param surfaceWidth  the width of the surface
     * @param surfaceHeight the height of the surface
     * @param closed        called once when the menu closes, whether an entry ran or not
     * @return the shown menu
     */
    public static @NotNull PopupMenu show(@NotNull EditorSkin skin, @NotNull UiLayerStack stack, @NotNull List<@NotNull MenuItem> items,
                                          float x, float y, float surfaceWidth, float surfaceHeight, @NotNull Runnable closed) {
        PopupMenu menu = new PopupMenu(skin, stack, items, closed);
        float width = menu.measureWidth();
        float height = menu.measureHeight();
        float left = Math.max(0, Math.min(x, surfaceWidth - width));
        float top = y + height > surfaceHeight ? Math.max(0, surfaceHeight - height) : y;

        menu.setBounds(Math.round(left), Math.round(top), width, height);
        stack.push(menu);

        return menu;
    }


    private final @NotNull UiLayerStack stack;
    private final @NotNull List<@NotNull MenuItem> items;
    private final @NotNull Runnable closed;

    private int highlighted;
    private @Nullable Predicate<@NotNull InputEvent> outsideHandler;

    private PopupMenu(@NotNull EditorSkin skin, @NotNull UiLayerStack stack, @NotNull List<@NotNull MenuItem> items, @NotNull Runnable closed) {
        super("editor-menu", skin, true);

        this.stack  = stack;
        this.items  = List.copyOf(items);
        this.closed = closed;

        this.highlighted    = -1;
        this.outsideHandler = null;
    }


    /**
     * Sets what takes a move outside the menu, and a press outside it once the menu closed.
     *
     * @param handler takes the event, positions on the surface; returns {@code true} if it handled the event
     */
    public void setOutsideHandler(@Nullable Predicate<@NotNull InputEvent> handler) {
        this.outsideHandler = handler;
    }

    /**
     * @return {@code true} if the menu still shows, {@code false} once it closed
     */
    public boolean isOpen() {
        return this.stack.contains(this);
    }


    /**
     * Closes the menu without running an entry.
     */
    public void close() {
        if (this.stack.remove(this)) {
            this.closed.run();
        }
    }

    /**
     * Handles an input event whose pointer position is relative to the layer's surface: entries under the pointer highlight, a released press on an
     * entry runs it, a press outside closes the menu before the outside handler sees it, and keys move and run the highlight.
     *
     * @param event the event
     * @return {@code true} always
     */
    @Override
    public boolean handleInput(@NotNull InputEvent event) {
        boolean inside = event.hasPosition() && this.contains(event.getX() - this.getX(), event.getY() - this.getY());
        Predicate<InputEvent> handler = this.outsideHandler;

        switch (event.getType()) {
            case POINTER_MOVED -> {
                if (inside) {
                    this.highlighted = this.findItem(event.getY() - this.getY());
                } else {
                    this.highlighted = -1;

                    if (handler != null) {
                        handler.test(event);
                    }
                }
            }
            case BUTTON_PRESSED -> {
                if (!inside) {
                    this.close();

                    if (handler != null) {
                        handler.test(event);
                    }
                }
            }
            case BUTTON_RELEASED -> {
                if (inside) {
                    this.runItem(this.findItem(event.getY() - this.getY()));
                }
            }
            case KEY_PRESSED, KEY_REPEATED -> this.handleMenuKey(event.getKey());
            default -> {
                // Other events stay with the menu.
            }
        }

        return true;
    }

    private void handleMenuKey(@NotNull Key key) {
        switch (key) {
            case ESCAPE -> this.close();
            case UP -> this.moveHighlight(-1);
            case DOWN -> this.moveHighlight(1);
            case ENTER, KEYPAD_ENTER -> this.runItem(this.highlighted);
            default -> {
                // Other keys do nothing in a menu.
            }
        }
    }

    private void moveHighlight(int step) {
        int count = this.items.size();

        for (int tried = 0; tried < count; tried++) {
            this.highlighted = Math.floorMod(this.highlighted + step, count);

            if (this.items.get(this.highlighted).isEnabled()) {
                return;
            }
        }
    }

    private void runItem(int index) {
        if (index < 0 || index >= this.items.size() || !this.items.get(index).isEnabled()) {
            return;
        }

        this.close();
        this.items.get(index).run();
    }

    private int findItem(float y) {
        float top = this.getSkin().getLine();

        for (int index = 0; index < this.items.size(); index++) {
            float height = this.getItemHeight(this.items.get(index));

            if (y >= top && y < top + height) {
                return index;
            }

            top += height;
        }

        return -1;
    }

    private float getItemHeight(@NotNull MenuItem item) {
        return item.isSeparator() ? this.getSkin().of(SEPARATOR_HEIGHT) : this.getSkin().getRowHeight();
    }

    private float measureWidth() {
        EditorSkin skin = this.getSkin();
        float widest = 0;

        for (MenuItem item : this.items) {
            widest = Math.max(widest, skin.measure(item.getText()));
        }

        return Math.round(Math.max(skin.of(MINIMUM_WIDTH), widest + skin.of(ICON_COLUMN) + 3 * skin.getPadding()));
    }

    private float measureHeight() {
        float height = 2 * this.getSkin().getLine();

        for (MenuItem item : this.items) {
            height += this.getItemHeight(item);
        }

        return height;
    }

    /**
     * Draws the widget itself, without its children: a framed panel with the entries, the highlighted one in the accent fill, switches
     * with their check marks.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        EditorSkin skin = this.getSkin();
        float line = skin.getLine();
        float iconColumn = skin.of(ICON_COLUMN);
        float width = this.getWidth();
        float top = y + line;

        skin.drawBox(canvas, x, y, width, this.getHeight(), EditorSkin.BAR, EditorSkin.LINE);

        for (int index = 0; index < this.items.size(); index++) {
            MenuItem item = this.items.get(index);
            float height = this.getItemHeight(item);

            if (item.isSeparator()) {
                skin.drawLineAcross(canvas, x + skin.getPadding(), Math.round(top + height * HALF), width - 2 * skin.getPadding());
            } else {
                boolean enabled = item.isEnabled();
                int color = enabled ? EditorSkin.TEXT : EditorSkin.TEXT_MUTED;

                if (index == this.highlighted && enabled) {
                    canvas.fillRectangle(x + line, top, width - 2 * line, height, EditorSkin.ACCENT_FILL);
                }

                if (item.isSwitch()) {
                    float size = skin.of(CHECK_SIZE);

                    skin.drawCheck(canvas, x + (iconColumn - size) * HALF + skin.getGap(), top + (height - size) * HALF, size,
                                   item.isChecked(), enabled);
                } else if (item.getIcon() != null) {
                    float size = Math.min(skin.getIconSize(), height - 2);

                    skin.drawIcon(canvas, item.getIcon(), x + (iconColumn - size) * HALF + skin.getGap(), top + (height - size) * HALF, size, color);
                }

                skin.drawText(canvas, item.getText(), x + iconColumn + skin.getPadding(), top, width - iconColumn - 2 * skin.getPadding(), height,
                              color);
            }

            top += height;
        }
    }
}
