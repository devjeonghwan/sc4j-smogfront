package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.render.CanvasState;
import org.fogofwarlabs.sc4j.engine.client.ui.Container;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Shows the entries of a tool as picture tiles with their names, in groups, under a search field that keeps the entries whose name holds the
 * typed text. A click chooses a tile, the chosen tile is framed in the accent colour, the wheel scrolls, and the pointer on a tile shows its
 * full name.
 */
public final class PicturePalette extends Container implements TooltipSource {
    private static final int SEARCH_LENGTH = 40;
    private static final float TILE_WIDTH = 70;
    private static final float TILE_INSET = 3;
    private static final float PICTURE_INSET = 2;
    private static final float WHEEL_STEP = 40;

    private static final class Cell {
        private final @Nullable PaletteEntry entry;
        private final @NotNull String header;
        private final float left;
        private final float top;

        private Cell(@Nullable PaletteEntry entry, @NotNull String header, float left, float top) {
            this.entry  = entry;
            this.header = header;
            this.left   = left;
            this.top    = top;
        }
    }


    private final @NotNull EditorSkin skin;
    private final @NotNull EditorTextField search;
    private final @NotNull VerticalScroll scroll;
    private final @NotNull List<@NotNull Cell> cells;
    private final @NotNull Consumer<@NotNull PaletteEntry> chosen;

    private @NotNull List<@NotNull PaletteEntry> entries;
    private @NotNull String filter;

    private @Nullable String selection;
    private @Nullable PaletteEntry hovered;

    private float tileWidth;
    private float contentHeight;

    /**
     * Creates an empty {@link PicturePalette} instance.
     *
     * @param skin   the skin
     * @param hint   the hint of the search field
     * @param chosen takes the entry the person clicks
     */
    public PicturePalette(@NotNull EditorSkin skin, @NotNull String hint, @NotNull Consumer<@NotNull PaletteEntry> chosen) {
        this.skin   = skin;
        this.search = new EditorTextField(skin, SEARCH_LENGTH);
        this.scroll = new VerticalScroll();
        this.cells  = new ArrayList<>();
        this.chosen = chosen;

        this.entries = List.of();
        this.filter  = "";

        this.selection = null;
        this.hovered   = null;

        this.tileWidth     = 0;
        this.contentHeight = 0;

        this.search.setHint(hint);
        this.search.setIcon("search");
        this.search.setOnEdited(text -> {
            this.filter = text.strip().toLowerCase(Locale.ROOT);
            this.placeCells();
        });
        this.add(this.search);
    }


    /**
     * Sets the entries, keeping the chosen one if it is still among them.
     *
     * @param entries the entries in their order, grouped by their group names
     */
    public void setEntries(@NotNull List<@NotNull PaletteEntry> entries) {
        this.entries = List.copyOf(entries);
        this.placeCells();
    }

    /**
     * @return the id of the chosen entry, or {@code null} for none
     */
    public @Nullable String getSelection() {
        return this.selection;
    }

    /**
     * Chooses an entry without reporting it.
     *
     * @param id the id of the entry, or {@code null} for none
     */
    public void setSelection(@Nullable String id) {
        this.selection = id;
    }

    /**
     * @return {@code true} if the widget takes presses, {@code false} otherwise
     */
    @Override
    public boolean isPressable() {
        return true;
    }


    /**
     * Called after the bounds changed: lays out the search field and the tiles.
     */
    @Override
    protected void onBoundsChanged() {
        this.search.setBounds(0, 0, this.getWidth(), this.skin.getRowHeight());
        this.placeCells();
    }

    private float getGridTop() {
        return this.skin.getRowHeight() + this.skin.getGap();
    }

    private float getTileHeight() {
        return this.tileWidth + this.skin.getRowHeight() - this.skin.getGap();
    }

    private void placeCells() {
        EditorSkin current = this.skin;
        float width = this.getWidth() - current.getScrollBar();
        int columns = Math.max(1, (int) (width / current.of(TILE_WIDTH)));
        String group = null;
        int column = 0;
        float top = 0;

        this.tileWidth = (float) Math.floor(width / columns);
        this.cells.clear();

        float tileHeight = this.getTileHeight();

        for (PaletteEntry entry : this.entries) {
            if (!this.filter.isEmpty() && !entry.getName().toLowerCase(Locale.ROOT).contains(this.filter)) {
                continue;
            }

            if (!entry.getGroup().equals(group)) {
                if (column > 0) {
                    top += tileHeight;
                }

                group  = entry.getGroup();
                column = 0;

                if (!group.isEmpty()) {
                    this.cells.add(new Cell(null, group, 0, top));
                    top += current.getRowHeight();
                }
            }

            this.cells.add(new Cell(entry, "", column * this.tileWidth, top));
            column++;

            if (column == columns) {
                column = 0;
                top += tileHeight;
            }
        }

        this.contentHeight = column > 0 ? top + tileHeight : top;
        this.scroll.setSizes(this.contentHeight, this.getHeight() - this.getGridTop());
    }

    private @Nullable PaletteEntry findEntry(float x, float y) {
        float gridY = y - this.getGridTop() + this.scroll.getOffset();

        if (y < this.getGridTop()) {
            return null;
        }

        for (Cell cell : this.cells) {
            if (cell.entry != null && x >= cell.left && x < cell.left + this.tileWidth &&
                gridY >= cell.top && gridY < cell.top + this.getTileHeight()) {
                return cell.entry;
            }
        }

        return null;
    }

    /**
     * Finds the tooltip at a point of the widget.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     * @return the tooltip, or {@code null} for none
     */
    @Override
    public @Nullable String findTooltip(float x, float y) {
        PaletteEntry entry = this.findEntry(x, y);

        return entry != null ? entry.getName() : null;
    }

    /**
     * Called when the pointer moves over the widget while it is hovered and holds no press.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     */
    @Override
    protected void onPointerMoved(float x, float y) {
        this.hovered = this.findEntry(x, y);
    }

    /**
     * Called when a left press goes to the widget: chooses the tile under the pointer.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     * @return {@code true} if the press itself activates the widget (the layer reports it), {@code false} otherwise
     */
    @Override
    protected boolean onPressed(float x, float y) {
        PaletteEntry entry = this.findEntry(x, y);

        if (entry != null) {
            this.selection = entry.getId();
            this.chosen.accept(entry);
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
     * Takes wheel steps while the widget is hovered or focused.
     *
     * @param steps the steps, positive toward the end
     * @return {@code true} if the widget used the steps, {@code false} otherwise
     */
    @Override
    public boolean handleWheel(int steps) {
        this.scroll.scrollBy(steps * this.skin.of(WHEEL_STEP));

        return true;
    }

    /**
     * Draws the widget itself, without its children: each picture in a dark square with its name under it, the chosen tile framed in the
     * accent colour, the hovered one lighter, and the group names as headings.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        EditorSkin current = this.skin;
        float gridTop = y + this.getGridTop();
        float gridHeight = this.getHeight() - this.getGridTop();
        float tileHeight = this.getTileHeight();
        float inset = current.of(TILE_INSET);
        float rowHeight = current.getRowHeight();

        this.scroll.setSizes(this.contentHeight, gridHeight);

        try (CanvasState ignored = canvas.save()) {
            canvas.setClip(Math.round(x), Math.round(gridTop), Math.round(this.getWidth()), Math.round(gridHeight));

            for (Cell cell : this.cells) {
                float top = gridTop + cell.top - this.scroll.getOffset();
                PaletteEntry entry = cell.entry;

                if (top > gridTop + gridHeight || top + tileHeight < gridTop) {
                    continue;
                }

                if (entry == null) {
                    current.drawText(canvas, cell.header, x + inset, top, this.getWidth() - 2 * inset, rowHeight, EditorSkin.TEXT_SECONDARY);
                    current.drawLineAcross(canvas, x + inset, top + rowHeight - current.of(TILE_INSET),
                                           this.getWidth() - 2 * inset - current.getScrollBar());

                    continue;
                }

                float left = x + cell.left;
                float pictureSize = this.tileWidth - 2 * inset;
                boolean chosenTile = entry.getId().equals(this.selection);
                boolean hoveredTile = entry == this.hovered && this.isHovered();

                canvas.fillRectangle(left + inset, top + inset, pictureSize, pictureSize, hoveredTile ? EditorSkin.HOVER : EditorSkin.FIELD);
                entry.getPicture().draw(canvas, left + inset + current.of(PICTURE_INSET), top + inset + current.of(PICTURE_INSET),
                                        pictureSize - current.of(2 * PICTURE_INSET));

                if (chosenTile) {
                    canvas.fillRectangle(left + inset, top + inset + pictureSize, pictureSize, rowHeight - inset, EditorSkin.ACCENT_FILL);
                    current.drawFrame(canvas, left + inset, top + inset, pictureSize, pictureSize + rowHeight - inset, current.getLine() * 2,
                                      EditorSkin.ACCENT);
                }

                current.drawCenteredText(canvas, entry.getName(), left + inset, top + inset + pictureSize, pictureSize, rowHeight - inset,
                                         chosenTile ? EditorSkin.TEXT : EditorSkin.TEXT_SECONDARY);
            }
        }

        this.scroll.draw(canvas, current, x + this.getWidth(), gridTop);
    }
}
