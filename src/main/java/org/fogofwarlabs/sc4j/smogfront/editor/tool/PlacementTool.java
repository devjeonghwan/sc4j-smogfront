package org.fogofwarlabs.sc4j.smogfront.editor.tool;

import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorSession;
import org.fogofwarlabs.sc4j.smogfront.editor.Symmetry;
import org.fogofwarlabs.sc4j.smogfront.editor.item.MapItem;
import org.fogofwarlabs.sc4j.smogfront.editor.item.WorldArea;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Places the chosen thing at the pointer: a click places one, a drag places more along the way, each a little apart, and the whole drag is one
 * step of the history. What would not fit shows in red and is not placed.
 */
public abstract class PlacementTool extends MapTool {
    private static final float MINIMUM_SPACING = 32;

    private static final int BLOCKED_COLOR = 0xE0503CFF;
    private static final int BLOCKED_FILL = 0xE0503C50;

    private @Nullable MapPointer pointer;
    private boolean placing;

    private float lastX;
    private float lastY;

    /**
     * Creates a {@link PlacementTool} instance.
     *
     * @param session the session the tool works on
     */
    protected PlacementTool(@NotNull EditorSession session) {
        super(session);

        this.pointer = null;
        this.placing = false;

        this.lastX = 0;
        this.lastY = 0;
    }


    /**
     * @return {@code true} while a press of the tool goes on, {@code false} otherwise
     */
    @Override
    public boolean isBusy() {
        return this.placing;
    }


    /**
     * Creates what a click at the pointer places.
     *
     * @param at the pointer
     * @return the item, or {@code null} if nothing is chosen or the pointer lies outside the map
     */
    protected abstract @Nullable MapItem createItem(@NotNull MapPointer at);

    /**
     * Tells whether an item fits where it stands; the default lets everything fit.
     *
     * @param item the item
     * @return {@code true} if it fits, {@code false} otherwise
     */
    protected boolean fits(@NotNull MapItem item) {
        return true;
    }

    /**
     * Creates the items a click at the pointer places: the item and its images of the chosen symmetry, each image at the image of the
     * item's place; an image at the place of an earlier one is left out.
     *
     * @return the items, empty if the pointer is off the map
     */
    protected final @NotNull List<@NotNull MapItem> createGhosts() {
        MapPointer current = this.pointer;

        return current != null ? this.createImages(current) : List.of();
    }

    private @NotNull List<@NotNull MapItem> createImages(@NotNull MapPointer at) {
        MapItem item = this.createItem(at);
        List<MapItem> items = new ArrayList<>();

        if (item == null) {
            return items;
        }

        GridTopology grid = this.getSession().getMap().getTileGrid();
        Symmetry symmetry = this.getSession().getOptions().getSymmetry();
        int count = symmetry.getImageCount(grid.getWorldWidth(), grid.getWorldHeight());

        items.add(item);

        for (int image = 1; image < count; image++) {
            float[] place = symmetry.findImage(image, item.getX(), item.getY(), grid.getWorldWidth(), grid.getWorldHeight());
            MapItem other = this.createItem(new MapPointer(place[0], place[1], at.getScreenX(), at.getScreenY(), at.getZoom(),
                                                           at.isShiftDown(), at.isControlDown()));

            if (other != null && items.stream().noneMatch(earlier -> earlier.getX() == other.getX() && earlier.getY() == other.getY())) {
                items.add(other);
            }
        }

        return items;
    }

    /**
     * Takes a left press on the map.
     *
     * @param pointer the pointer
     */
    @Override
    public void press(@NotNull MapPointer pointer) {
        this.pointer = pointer;
        this.placing = true;

        this.getSession().startLongChange();
        this.placeAt(pointer);
    }

    /**
     * Takes a move of the pointer while the left button that pressed on the map is held.
     *
     * @param pointer the pointer
     */
    @Override
    public void drag(@NotNull MapPointer pointer) {
        this.pointer = pointer;

        MapItem item = this.createItem(pointer);

        if (item == null) {
            return;
        }

        WorldArea area = item.measure(this.getSession().getMap(), this.getSession().getSizes());
        float spacing = Math.max(MINIMUM_SPACING, Math.max(area.getWidth(), area.getHeight()));

        if (Math.abs(pointer.getWorldX() - this.lastX) >= spacing || Math.abs(pointer.getWorldY() - this.lastY) >= spacing) {
            this.placeAt(pointer);
        }
    }

    private void placeAt(@NotNull MapPointer at) {
        List<MapItem> items = this.createImages(at);

        if (items.isEmpty() || !this.fits(items.getFirst())) {
            return;
        }

        for (MapItem item : items) {
            if (this.fits(item)) {
                item.addTo(this.getSession().getMap());
            }
        }

        this.lastX = at.getWorldX();
        this.lastY = at.getWorldY();

        this.getSession().reportCellsChanged();
    }

    /**
     * Takes the release of the left button that pressed on the map.
     *
     * @param pointer the pointer
     */
    @Override
    public void release(@NotNull MapPointer pointer) {
        this.cancel();
    }

    /**
     * Stops what a press began without finishing it, such as when the tool changes or Escape is pressed during a drag; what it changed so far
     * stays as one step of the history.
     */
    @Override
    public void cancel() {
        if (this.placing) {
            this.placing = false;
            this.getSession().finishLongChange();
        }
    }

    /**
     * Takes a move of the pointer over the map while no button is held, or its leaving of the map.
     *
     * @param pointer the pointer, or {@code null} once it left the map
     */
    @Override
    public void hover(@Nullable MapPointer pointer) {
        this.pointer = pointer;
    }

    /**
     * Draws the tool's marks over the map that the view does not draw.
     *
     * @param overlay draws in world units
     */
    @Override
    public void draw(@NotNull MapOverlay overlay) {
        for (MapItem ghost : this.createGhosts()) {
            if (!this.fits(ghost)) {
                WorldArea area = ghost.measure(this.getSession().getMap(), this.getSession().getSizes());

                overlay.fill(area, BLOCKED_FILL);
                overlay.drawFrame(area, BLOCKED_COLOR);
            }
        }
    }
}
