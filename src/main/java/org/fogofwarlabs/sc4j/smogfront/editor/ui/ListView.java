package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.render.CanvasState;
import org.fogofwarlabs.sc4j.engine.client.ui.UiKey;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/**
 * Shows rows of {@link ListEntry}s in a scrolled list with one chosen row. A click chooses a row, a double click or Enter activates it, the up
 * and down keys move the choice, the wheel scrolls, and a right click chooses the row under the pointer and opens its context menu. Only whole
 * rows show: the list shows as many rows as fit in its height.
 */
public final class ListView extends EditorWidget implements ContextMenuSource {
    /**
     * The selection of a list without a chosen row.
     */
    public static final int NO_SELECTION = -1;

    private static final long DOUBLE_CLICK_TIME = 400;
    private static final float WHEEL_ROWS = 3;

    private final @NotNull VerticalScroll scroll;

    private @NotNull List<@NotNull ListEntry> entries;
    private @NotNull String emptyText;

    private int selection;
    private int hovered;

    private long lastClickTime;
    private int lastClickRow;

    private @Nullable IntConsumer selected;
    private @Nullable IntConsumer activated;
    private @Nullable IntFunction<@Nullable List<@NotNull MenuItem>> contextMenu;

    /**
     * Creates an empty {@link ListView} instance.
     *
     * @param skin the skin
     */
    public ListView(@NotNull EditorSkin skin) {
        super(skin);

        this.scroll = new VerticalScroll();

        this.entries   = List.of();
        this.emptyText = "";

        this.selection = NO_SELECTION;
        this.hovered   = NO_SELECTION;

        this.lastClickTime = 0;
        this.lastClickRow  = NO_SELECTION;

        this.selected    = null;
        this.activated   = null;
        this.contextMenu = null;
    }


    /**
     * @return the rows
     */
    public @NotNull List<@NotNull ListEntry> getEntries() {
        return this.entries;
    }

    /**
     * Sets the rows, keeping the chosen index within them.
     *
     * @param entries the rows
     */
    public void setEntries(@NotNull List<@NotNull ListEntry> entries) {
        this.entries   = List.copyOf(entries);
        this.selection = Math.min(this.selection, this.entries.size() - 1);
    }

    /**
     * Sets the text shown while the list has no rows.
     *
     * @param emptyText the text
     */
    public void setEmptyText(@NotNull String emptyText) {
        this.emptyText = emptyText;
    }

    /**
     * @return the index of the chosen row, or {@link #NO_SELECTION}
     */
    public int getSelection() {
        return this.selection;
    }

    /**
     * Chooses a row without reporting it and scrolls it into view.
     *
     * @param selection the index, or {@link #NO_SELECTION}
     */
    public void setSelection(int selection) {
        this.selection = selection >= 0 && selection < this.entries.size() ? selection : NO_SELECTION;

        if (this.selection != NO_SELECTION) {
            this.scroll.setSizes(this.entries.size() * this.getSkin().getRowHeight(), this.getViewHeight());
            this.scroll.reveal(this.selection * this.getSkin().getRowHeight(), this.getSkin().getRowHeight());
        }
    }

    /**
     * Sets what takes the index of a row the person chooses.
     *
     * @param selected takes the index
     */
    public void setOnSelected(@Nullable IntConsumer selected) {
        this.selected = selected;
    }

    /**
     * Sets what takes the index of a row the person activates with a double click or Enter.
     *
     * @param activated takes the index
     */
    public void setOnActivated(@Nullable IntConsumer activated) {
        this.activated = activated;
    }

    /**
     * Sets what gives the context menu of a row.
     *
     * @param contextMenu gives the entries for the index of the row
     */
    public void setContextMenu(@Nullable IntFunction<@Nullable List<@NotNull MenuItem>> contextMenu) {
        this.contextMenu = contextMenu;
    }

    /**
     * @return {@code true} if the widget takes presses, {@code false} otherwise
     */
    @Override
    public boolean isPressable() {
        return true;
    }

    /**
     * @return {@code true} if the widget takes the focus, {@code false} otherwise
     */
    @Override
    public boolean isFocusable() {
        return true;
    }


    /**
     * Gives the height that shows rows: whole rows only, so that no row shows cut at the bottom.
     */
    private float getViewHeight() {
        float rowHeight = this.getSkin().getRowHeight();

        return Math.max(rowHeight, (float) Math.floor(this.getHeight() / rowHeight) * rowHeight);
    }

    private int findRow(float y) {
        if (y >= this.getViewHeight()) {
            return NO_SELECTION;
        }

        int row = (int) Math.floor((y + this.scroll.getOffset()) / this.getSkin().getRowHeight());

        return row >= 0 && row < this.entries.size() ? row : NO_SELECTION;
    }

    private boolean isHeading(int row) {
        return row >= 0 && row < this.entries.size() && this.entries.get(row).isHeading();
    }

    /**
     * Finds the next row that can be chosen from a row in a direction, or the row itself if there is none.
     */
    private int findChoosable(int row, int direction) {
        int count = this.entries.size();

        for (int next = row; next >= 0 && next < count; next += direction) {
            if (!this.isHeading(next)) {
                return next;
            }
        }

        return this.isHeading(this.selection) ? NO_SELECTION : this.selection;
    }

    /**
     * Finds the tooltip at a point: the tooltip of the whole widget.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     * @return the tooltip, or {@code null} for none
     */
    @Override
    public @Nullable String findTooltip(float x, float y) {
        int row = this.findRow(y);
        String rowTooltip = row != NO_SELECTION ? this.entries.get(row).getTooltip() : null;

        return rowTooltip != null ? rowTooltip : super.findTooltip(x, y);
    }

    private void choose(int row) {
        if (this.isHeading(row)) {
            return;
        }

        if (row != this.selection) {
            this.setSelection(row);

            IntConsumer current = this.selected;

            if (current != null) {
                current.accept(this.selection);
            }
        }
    }

    private void activateRow(int row) {
        IntConsumer current = this.activated;

        if (current != null && row != NO_SELECTION) {
            current.accept(row);
        }
    }

    /**
     * Called when the pointer moves over the widget while it is hovered and holds no press.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     */
    @Override
    protected void onPointerMoved(float x, float y) {
        this.hovered = this.findRow(y);
    }

    /**
     * Called when a left press goes to the widget: chooses the row under the pointer, and a second press on it in a short time activates it.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     * @return {@code true} if the press itself activates the widget (the layer reports it), {@code false} otherwise
     */
    @Override
    protected boolean onPressed(float x, float y) {
        int row = this.findRow(y);
        long now = System.currentTimeMillis();
        boolean twice = row != NO_SELECTION && row == this.lastClickRow && now - this.lastClickTime < DOUBLE_CLICK_TIME;

        this.choose(row);
        this.lastClickTime = twice ? 0 : now;
        this.lastClickRow  = row;

        if (twice) {
            this.activateRow(row);
        }

        return false;
    }

    /**
     * Called when the press of the widget is released, on the widget or elsewhere. The widget no longer holds the press ({@link #isPressed}).
     *
     * @param x      the x relative to the widget
     * @param y      the y relative to the widget
     * @param inside {@code true} if the release lies on the widget (a press there would go to it), {@code false} if it lies elsewhere
     * @return {@code true} if a release on the widget activates it (the layer reports it), {@code false} otherwise
     */
    @Override
    protected boolean onReleased(float x, float y, boolean inside) {
        return false;
    }

    /**
     * Finds the entries of the context menu at a point of the widget, after the widget reacted to the right click (such as choosing the row
     * under it).
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     * @return the entries, or {@code null} for no menu
     */
    @Override
    public @Nullable List<@NotNull MenuItem> findContextMenu(float x, float y) {
        IntFunction<List<MenuItem>> current = this.contextMenu;

        if (current == null) {
            return null;
        }

        int row = this.findRow(y);

        this.choose(row);

        return current.apply(row);
    }

    /**
     * Takes wheel steps while the widget is hovered or focused.
     *
     * @param steps the steps, positive toward the end
     * @return {@code true} if the widget used the steps, {@code false} otherwise
     */
    @Override
    public boolean handleWheel(int steps) {
        this.scroll.setSizes(this.entries.size() * this.getSkin().getRowHeight(), this.getViewHeight());
        this.scroll.scrollBy(steps * WHEEL_ROWS * this.getSkin().getRowHeight());

        return true;
    }

    /**
     * Takes a key while the widget has the focus: Up, Down, Home and End move the choice, and Enter activates the chosen row.
     *
     * @param key the key
     * @return {@code true} if the widget used the key, {@code false} to let the layer handle it
     */
    @Override
    public boolean handleKey(@NotNull UiKey key) {
        int count = this.entries.size();

        switch (key) {
            case UP -> this.choose(this.findChoosable(Math.max(0, this.selection - 1), -1));
            case DOWN -> this.choose(this.findChoosable(Math.min(count - 1, this.selection + 1), 1));
            case HOME -> this.choose(count > 0 ? this.findChoosable(0, 1) : NO_SELECTION);
            case END -> this.choose(this.findChoosable(count - 1, -1));
            case ENTER -> this.activateRow(this.selection);
            default -> {
                return false;
            }
        }

        return true;
    }

    /**
     * Draws the widget itself, without its children: a field with the visible rows, the chosen one in the accent fill, each with its icon,
     * text and detail, and the scroll bar; an empty list shows its empty text.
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
        float rowHeight = skin.getRowHeight();
        float padding = skin.getPadding();
        float viewHeight = this.getViewHeight();

        skin.drawBox(canvas, x, y, width, height, EditorSkin.FIELD, this.isFocused() ? EditorSkin.ACCENT : EditorSkin.LINE);

        this.scroll.setSizes(this.entries.size() * rowHeight, viewHeight);

        if (this.entries.isEmpty()) {
            skin.drawText(canvas, this.emptyText, x + padding, y, width - 2 * padding, rowHeight, EditorSkin.TEXT_MUTED);

            return;
        }

        try (CanvasState ignored = canvas.save()) {
            canvas.setClip(Math.round(x), Math.round(y), Math.round(width), Math.round(viewHeight));

            int first = (int) (this.scroll.getOffset() / rowHeight);

            for (int row = first; row < this.entries.size(); row++) {
                float top = y + row * rowHeight - this.scroll.getOffset();

                if (top >= y + viewHeight) {
                    break;
                }

                this.drawRow(canvas, this.entries.get(row), row, x, top, width, rowHeight);
            }
        }

        this.scroll.draw(canvas, skin, x + width, y);
    }

    private void drawRow(@NotNull Canvas canvas, @NotNull ListEntry entry, int row, float x, float top, float width, float rowHeight) {
        EditorSkin skin = this.getSkin();
        float padding = skin.getPadding();
        float left = x + padding;
        float right = x + width - padding - (this.scroll.isNeeded() ? skin.getScrollBar() : 0);
        int color = entry.isDimmed() ? EditorSkin.TEXT_MUTED : entry.getColor();

        if (entry.isHeading()) {
            float headingDetail = entry.getDetail().isEmpty() ? 0 : skin.measure(entry.getDetail());

            skin.drawText(canvas, entry.getText(), left, top, right - left - headingDetail, rowHeight, EditorSkin.TEXT_SECONDARY);
            skin.drawRightText(canvas, entry.getDetail(), right - headingDetail, top, headingDetail, rowHeight, EditorSkin.TEXT_MUTED);
            skin.drawLineAcross(canvas, left, top + rowHeight - skin.getLine(), right - left);

            return;
        }

        if (row == this.selection) {
            canvas.fillRectangle(x + skin.getLine(), top, width - 2 * skin.getLine(), rowHeight, EditorSkin.ACCENT_FILL);
        } else if (row == this.hovered && this.isHovered()) {
            canvas.fillRectangle(x + skin.getLine(), top, width - 2 * skin.getLine(), rowHeight, EditorSkin.HOVER);
        }

        String icon = entry.getIcon();

        if (icon != null) {
            float size = Math.min(skin.getIconSize(), rowHeight - 2);

            skin.drawIcon(canvas, icon, left, top + (rowHeight - size) / 2, size, color);
            left += size + skin.getGap();
        }

        float detailWidth = entry.getDetail().isEmpty() ? 0 : Math.min(skin.measure(entry.getDetail()), (right - left) / 2);

        skin.drawText(canvas, entry.getText(), left, top, right - left - detailWidth - skin.getGap(), rowHeight, color);

        if (detailWidth > 0) {
            skin.drawRightText(canvas, entry.getDetail(), right - detailWidth, top, detailWidth, rowHeight, EditorSkin.TEXT_SECONDARY);
        }
    }
}
