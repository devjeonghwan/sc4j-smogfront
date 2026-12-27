package org.fogofwarlabs.sc4j.smogfront.editor.tool;

import org.fogofwarlabs.sc4j.engine.map.RectangleRegion;
import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorSession;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorTool;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorView;
import org.fogofwarlabs.sc4j.smogfront.editor.item.LocationItem;
import org.fogofwarlabs.sc4j.smogfront.editor.item.MapItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Draws locations: a drag draws a new location on the walk cells, named with the first free number, and selects it; a click inside a location
 * selects it. The edges, the name and the handles of a location move it and change its bounds as the select tool does.
 */
public final class LocationTool extends MapTool {
    private static int snap(float value, float step, int limit, boolean up) {
        float cells = value / step;

        return Math.clamp(Math.round((up ? (float) Math.ceil(cells) : (float) Math.floor(cells)) * step), 0, limit);
    }


    private final @NotNull SelectTool editing;

    private boolean drawing;
    private boolean delegated;

    private float pressX;
    private float pressY;
    private float pointerX;
    private float pointerY;

    /**
     * Creates a {@link LocationTool} instance.
     *
     * @param session the session the tool works on
     */
    public LocationTool(@NotNull EditorSession session) {
        super(session);

        this.editing = new SelectTool(session);

        this.drawing   = false;
        this.delegated = false;

        this.pressX   = 0;
        this.pressY   = 0;
        this.pointerX = 0;
        this.pointerY = 0;
    }


    /**
     * @return the tool this class does
     */
    @Override
    public @NotNull EditorTool getKind() {
        return EditorTool.LOCATIONS;
    }

    /**
     * @return {@code true} while a press of the tool goes on, {@code false} otherwise
     */
    @Override
    public boolean isBusy() {
        return this.drawing || this.delegated;
    }


    /**
     * Takes a left press on the map.
     *
     * @param pointer the pointer
     */
    @Override
    public void press(@NotNull MapPointer pointer) {
        boolean onLocation = this.getSession().findLocationAt(pointer.getWorldX(), pointer.getWorldY(), pointer.getZoom()) != null;

        if (this.editing.hasHandleAt(pointer) || onLocation) {
            this.delegated = true;
            this.editing.press(pointer);

            return;
        }

        this.drawing  = true;
        this.pressX   = pointer.getWorldX();
        this.pressY   = pointer.getWorldY();
        this.pointerX = this.pressX;
        this.pointerY = this.pressY;
    }

    /**
     * Takes a move of the pointer while the left button that pressed on the map is held.
     *
     * @param pointer the pointer
     */
    @Override
    public void drag(@NotNull MapPointer pointer) {
        if (this.delegated) {
            this.editing.drag(pointer);
        }

        this.pointerX = pointer.getWorldX();
        this.pointerY = pointer.getWorldY();
    }

    /**
     * Takes the release of the left button that pressed on the map.
     *
     * @param pointer the pointer
     */
    @Override
    public void release(@NotNull MapPointer pointer) {
        if (this.delegated) {
            this.delegated = false;
            this.editing.release(pointer);

            return;
        }

        if (!this.drawing) {
            return;
        }

        this.drawing  = false;
        this.pointerX = pointer.getWorldX();
        this.pointerY = pointer.getWorldY();

        EditorSession session = this.getSession();
        RectangleRegion drawn = this.createArea(session.findNewLocationName());

        if (drawn.getRight() - drawn.getLeft() <= 0 || drawn.getBottom() - drawn.getTop() <= 0) {
            LocationItem found = this.findLocationInside(this.pressX, this.pressY);

            if (found != null) {
                session.select(List.of(found));
            } else {
                session.clearSelection();
            }

            return;
        }

        LocationItem created = new LocationItem(drawn);

        session.change(() -> {
            created.addTo(session.getMap());
            session.getSelection().set(List.<MapItem>of(created));
        });
    }

    private @Nullable LocationItem findLocationInside(float x, float y) {
        LocationItem found = null;
        float foundSize = Float.MAX_VALUE;

        for (RectangleRegion location : this.getSession().getMap().getLocations()) {
            float size = (float) (location.getRight() - location.getLeft()) * (location.getBottom() - location.getTop());

            if (x >= location.getLeft() && x < location.getRight() && y >= location.getTop() && y < location.getBottom() && size < foundSize) {
                found     = new LocationItem(location);
                foundSize = size;
            }
        }

        return found;
    }

    /**
     * Stops what a press began without finishing it, such as when the tool changes or Escape is pressed during a drag; what it changed so far
     * stays as one step of the history.
     */
    @Override
    public void cancel() {
        this.editing.cancel();

        this.drawing   = false;
        this.delegated = false;
    }

    /**
     * Creates the rectangle from where the drawing started to the pointer, on the walk cells and inside the map.
     */
    private @NotNull RectangleRegion createArea(@NotNull String name) {
        GridTopology grid = this.getSession().getMap().getTileGrid();
        float step = this.getWalkStep();
        int left = snap(Math.min(this.pressX, this.pointerX), step, grid.getWorldWidth(), false);
        int top = snap(Math.min(this.pressY, this.pointerY), step, grid.getWorldHeight(), false);
        int right = snap(Math.max(this.pressX, this.pointerX), step, grid.getWorldWidth(), true);
        int bottom = snap(Math.max(this.pressY, this.pointerY), step, grid.getWorldHeight(), true);

        return new RectangleRegion(name, left, top, right, bottom);
    }

    /**
     * Sets the tool's marks of the map view.
     *
     * @param marks the marks, cleared before
     */
    @Override
    public void mark(EditorView.@NotNull Marks marks) {
        if (this.drawing) {
            marks.setArea(this.createArea(""));
        }
    }

    /**
     * Draws the tool's marks over the map that the view does not draw.
     *
     * @param overlay draws in world units
     */
    @Override
    public void draw(@NotNull MapOverlay overlay) {
        this.editing.draw(overlay);
    }
}
