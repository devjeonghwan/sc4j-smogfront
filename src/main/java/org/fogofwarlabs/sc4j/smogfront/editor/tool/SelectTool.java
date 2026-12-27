package org.fogofwarlabs.sc4j.smogfront.editor.tool;

import org.fogofwarlabs.sc4j.engine.client.input.Key;
import org.fogofwarlabs.sc4j.engine.map.RectangleRegion;
import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorSession;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorTool;
import org.fogofwarlabs.sc4j.smogfront.editor.MirroredItems;
import org.fogofwarlabs.sc4j.smogfront.editor.item.LocationItem;
import org.fogofwarlabs.sc4j.smogfront.editor.item.MapItem;
import org.fogofwarlabs.sc4j.smogfront.editor.item.WorldArea;
import org.fogofwarlabs.sc4j.smogfront.editor.ui.EditorSkin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Selects what stands on the map and changes it: a click selects the item under the pointer, a shift click adds it to the selection or takes it
 * out, a drag from empty ground selects what the box holds, and a drag from a selected item moves the selection on the walk cells, freely with
 * shift. The handles at the corners and edges of a selected location change its bounds. Delete removes the selection, the arrow keys move it by
 * a walk cell, by a whole cell with shift or for a building, and Escape empties it. Moves and removals are repeated on the images of the
 * selection under the chosen symmetry.
 */
public final class SelectTool extends MapTool {
    private static final float DRAG_DISTANCE = 4;
    private static final float HANDLE_REACH = 7;
    private static final int BOX_FILL = EditorSkin.ACCENT_FILL;
    private static final int HALF = 2;

    private enum State {
        IDLE,
        PRESSED,
        MOVING,
        BOXING,
        RESIZING
    }


    private @NotNull State state;
    private boolean adding;

    private float pressX;
    private float pressY;
    private float pressScreenX;
    private float pressScreenY;
    private float pointerX;
    private float pointerY;

    private @NotNull List<@NotNull MapItem> originals;
    private @NotNull MirroredItems moving;
    private @NotNull List<@NotNull MapItem> current;

    private @Nullable LocationItem resized;
    private boolean leftEdge;
    private boolean rightEdge;
    private boolean topEdge;
    private boolean bottomEdge;

    /**
     * Creates a {@link SelectTool} instance.
     *
     * @param session the session the tool works on
     */
    public SelectTool(@NotNull EditorSession session) {
        super(session);

        this.state  = State.IDLE;
        this.adding = false;

        this.pressX       = 0;
        this.pressY       = 0;
        this.pressScreenX = 0;
        this.pressScreenY = 0;
        this.pointerX     = 0;
        this.pointerY     = 0;

        this.originals = List.of();
        this.moving    = MirroredItems.alone(List.of());
        this.current   = List.of();

        this.resized    = null;
        this.leftEdge   = false;
        this.rightEdge  = false;
        this.topEdge    = false;
        this.bottomEdge = false;
    }


    /**
     * @return the tool this class does
     */
    @Override
    public @NotNull EditorTool getKind() {
        return EditorTool.SELECT;
    }

    /**
     * @return {@code true} while a press of the tool goes on, {@code false} otherwise
     */
    @Override
    public boolean isBusy() {
        return this.state != State.IDLE;
    }


    /**
     * Takes a left press on the map.
     *
     * @param pointer the pointer
     */
    @Override
    public void press(@NotNull MapPointer pointer) {
        EditorSession session = this.getSession();

        this.pressX       = pointer.getWorldX();
        this.pressY       = pointer.getWorldY();
        this.pressScreenX = pointer.getScreenX();
        this.pressScreenY = pointer.getScreenY();
        this.pointerX     = this.pressX;
        this.pointerY     = this.pressY;
        this.adding       = pointer.isShiftDown();

        if (!pointer.isShiftDown() && this.findHandle(pointer, true)) {
            return;
        }

        MapItem item = session.findItemAt(pointer.getWorldX(), pointer.getWorldY(), pointer.toWorld(PICK_REACH), pointer.getZoom());

        if (item == null) {
            this.state = State.BOXING;

            return;
        }

        if (pointer.isShiftDown()) {
            session.toggleSelected(item);
            this.state = State.IDLE;

            return;
        }

        if (!session.getSelection().contains(item)) {
            session.select(List.of(item));
        }

        this.originals = List.of(item);
        this.state     = State.PRESSED;
    }

    /**
     * Tells whether a handle of a selected location lies under the pointer.
     *
     * @param pointer the pointer
     * @return {@code true} if a handle lies under it, {@code false} otherwise
     */
    public boolean hasHandleAt(@NotNull MapPointer pointer) {
        return this.findHandle(pointer, false);
    }

    /**
     * Finds a handle of a selected location under the pointer, and starts changing the bounds of the location with it if asked.
     */
    private boolean findHandle(@NotNull MapPointer pointer, boolean grab) {
        float reach = pointer.toWorld(HANDLE_REACH);

        for (MapItem item : this.getSession().getSelection().getItems()) {
            if (!(item instanceof LocationItem location)) {
                continue;
            }

            WorldArea area = location.measure(this.getSession().getMap(), this.getSession().getSizes());
            float x = pointer.getWorldX();
            float y = pointer.getWorldY();

            if (!area.grow(reach).contains(x, y)) {
                continue;
            }

            boolean nearLeft = Math.abs(x - area.getLeft()) <= reach;
            boolean nearRight = Math.abs(x - area.getRight()) <= reach;
            boolean nearTop = Math.abs(y - area.getTop()) <= reach;
            boolean nearBottom = Math.abs(y - area.getBottom()) <= reach;
            boolean nearMiddleX = Math.abs(x - (area.getLeft() + area.getRight()) / HALF) <= reach;
            boolean nearMiddleY = Math.abs(y - (area.getTop() + area.getBottom()) / HALF) <= reach;
            boolean corner = (nearLeft || nearRight) && (nearTop || nearBottom);
            boolean side = (nearLeft || nearRight) && nearMiddleY || (nearTop || nearBottom) && nearMiddleX;

            if ((corner || side) && !grab) {
                return true;
            }

            if (corner || side) {
                this.leftEdge   = nearLeft;
                this.rightEdge  = nearRight && !nearLeft;
                this.topEdge    = nearTop;
                this.bottomEdge = nearBottom && !nearTop;
                this.resized    = location;
                this.state      = State.RESIZING;

                this.getSession().select(List.of(location));
                this.getSession().startLongChange();

                return true;
            }
        }

        return false;
    }

    /**
     * Takes a move of the pointer while the left button that pressed on the map is held.
     *
     * @param pointer the pointer
     */
    @Override
    public void drag(@NotNull MapPointer pointer) {
        this.pointerX = pointer.getWorldX();
        this.pointerY = pointer.getWorldY();

        switch (this.state) {
            case PRESSED -> {
                float distance = Math.max(Math.abs(pointer.getScreenX() - this.pressScreenX), Math.abs(pointer.getScreenY() - this.pressScreenY));

                if (distance >= DRAG_DISTANCE) {
                    this.originals = this.getSession().getSelection().getItems();
                    this.moving    = this.getSession().findSelectionImages();
                    this.current   = this.moving.listAll();
                    this.state     = State.MOVING;

                    this.getSession().startLongChange();
                    this.moveTo(pointer);
                }
            }
            case MOVING -> this.moveTo(pointer);
            case RESIZING -> this.resizeTo(pointer);
            default -> {
            }
        }
    }

    private void moveTo(@NotNull MapPointer pointer) {
        float distanceX = pointer.getWorldX() - this.pressX;
        float distanceY = pointer.getWorldY() - this.pressY;
        int offsetX = pointer.isShiftDown() ? Math.round(distanceX) : this.snapToWalkStep(distanceX);
        int offsetY = pointer.isShiftDown() ? Math.round(distanceY) : this.snapToWalkStep(distanceY);
        List<MapItem> moved = this.moving.moveAll(this.getSession().getMap(), offsetX, offsetY);

        this.getSession().replaceItems(this.current, moved);

        this.current = moved;
    }

    private void resizeTo(@NotNull MapPointer pointer) {
        LocationItem location = this.resized;

        if (location == null) {
            return;
        }

        GridTopology grid = this.getSession().getMap().getTileGrid();
        RectangleRegion shown = location.getLocation();
        int step = Math.max(1, Math.round(this.getWalkStep()));
        int x = Math.clamp(this.snapToWalkStep(pointer.getWorldX()), 0, grid.getWorldWidth());
        int y = Math.clamp(this.snapToWalkStep(pointer.getWorldY()), 0, grid.getWorldHeight());
        int left = this.leftEdge ? Math.min(x, shown.getRight() - step) : shown.getLeft();
        int right = this.rightEdge ? Math.max(x, shown.getLeft() + step) : shown.getRight();
        int top = this.topEdge ? Math.min(y, shown.getBottom() - step) : shown.getTop();
        int bottom = this.bottomEdge ? Math.max(y, shown.getTop() + step) : shown.getBottom();
        LocationItem next = new LocationItem(new RectangleRegion(shown.getName(), left, top, right, bottom));

        this.getSession().replaceItems(List.of(location), List.of(next));

        this.resized = next;
    }

    /**
     * Takes the release of the left button that pressed on the map.
     *
     * @param pointer the pointer
     */
    @Override
    public void release(@NotNull MapPointer pointer) {
        EditorSession session = this.getSession();

        switch (this.state) {
            case PRESSED -> session.select(this.originals);
            case MOVING, RESIZING -> session.finishLongChange();
            case BOXING -> {
                float distance = Math.max(Math.abs(pointer.getScreenX() - this.pressScreenX), Math.abs(pointer.getScreenY() - this.pressScreenY));

                if (distance < DRAG_DISTANCE) {
                    if (!this.adding) {
                        session.clearSelection();
                    }
                } else {
                    List<MapItem> found = session.findItemsIn(new WorldArea(this.pressX, this.pressY, pointer.getWorldX(), pointer.getWorldY()));

                    if (this.adding) {
                        session.addToSelection(found);
                    } else {
                        session.select(found);
                    }
                }
            }
            default -> {
            }
        }

        this.reset();
    }

    /**
     * Stops what a press began without finishing it, such as when the tool changes or Escape is pressed during a drag; what it changed so far
     * stays as one step of the history.
     */
    @Override
    public void cancel() {
        if (this.state == State.MOVING || this.state == State.RESIZING) {
            this.getSession().finishLongChange();
        }

        this.reset();
    }

    private void reset() {
        this.state     = State.IDLE;
        this.originals = List.of();
        this.moving    = MirroredItems.alone(List.of());
        this.current   = List.of();
        this.resized   = null;
    }

    /**
     * Takes a key the workspace did not use: Delete and Backspace remove the selection, and the arrow keys move it.
     *
     * @param key     the key
     * @param shift   whether a shift key is held
     * @param control whether a control key is held
     * @return {@code true} if the tool used the key, {@code false} otherwise
     */
    @Override
    public boolean handleKey(@NotNull Key key, boolean shift, boolean control) {
        EditorSession session = this.getSession();
        boolean selected = !session.getSelection().isEmpty();
        GridTopology grid = session.getMap().getTileGrid();
        boolean onCells = shift || session.getSelection().getItems().stream().anyMatch(MapItem::isOnCells);
        int stepX = onCells ? grid.getCellWidth() : Math.round(this.getWalkStep());
        int stepY = onCells ? grid.getCellHeight() : Math.round(this.getWalkStep());

        if (!selected || control) {
            return false;
        }

        switch (key) {
            case DELETE, BACKSPACE -> session.deleteSelection();
            case LEFT -> session.moveSelection(-stepX, 0);
            case RIGHT -> session.moveSelection(stepX, 0);
            case UP -> session.moveSelection(0, -stepY);
            case DOWN -> session.moveSelection(0, stepY);
            default -> {
                return false;
            }
        }

        return true;
    }

    /**
     * Draws the tool's marks over the map that the view does not draw.
     *
     * @param overlay draws in world units
     */
    @Override
    public void draw(@NotNull MapOverlay overlay) {
        if (this.state == State.BOXING) {
            WorldArea box = new WorldArea(this.pressX, this.pressY, this.pointerX, this.pointerY);

            overlay.fill(box, BOX_FILL);
            overlay.drawFrame(box, EditorSkin.ACCENT);
        }

        for (MapItem item : this.getSession().getSelection().getItems()) {
            if (item instanceof LocationItem location) {
                WorldArea area = location.measure(this.getSession().getMap(), this.getSession().getSizes());
                float middleX = (area.getLeft() + area.getRight()) / HALF;
                float middleY = (area.getTop() + area.getBottom()) / HALF;

                overlay.drawHandle(area.getLeft(), area.getTop());
                overlay.drawHandle(middleX, area.getTop());
                overlay.drawHandle(area.getRight(), area.getTop());
                overlay.drawHandle(area.getRight(), middleY);
                overlay.drawHandle(area.getRight(), area.getBottom());
                overlay.drawHandle(middleX, area.getBottom());
                overlay.drawHandle(area.getLeft(), area.getBottom());
                overlay.drawHandle(area.getLeft(), middleY);
            }
        }
    }
}
