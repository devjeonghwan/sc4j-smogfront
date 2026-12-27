package org.fogofwarlabs.sc4j.smogfront.editor.tool;

import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.smogfront.editor.*;
import org.fogofwarlabs.sc4j.smogfront.editor.item.MapItem;
import org.fogofwarlabs.sc4j.smogfront.editor.item.StartItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Sets the start location of the chosen player at the cell under the pointer, in the place of the player's former start.
 */
public final class StartTool extends MapTool {
    private @Nullable MapPointer pointer;

    /**
     * Creates a {@link StartTool} instance.
     *
     * @param session the session the tool works on
     */
    public StartTool(@NotNull EditorSession session) {
        super(session);

        this.pointer = null;
    }


    /**
     * @return the tool this class does
     */
    @Override
    public @NotNull EditorTool getKind() {
        return EditorTool.STARTS;
    }


    private @Nullable StartItem createStart(@NotNull MapPointer at, int slot) {
        EditorMap map = this.getSession().getMap();
        GridTopology grid = map.getTileGrid();

        if (slot >= map.getNeutralSlot() || at.getWorldX() < 0 || at.getWorldY() < 0 || at.getWorldX() >= grid.getWorldWidth() ||
            at.getWorldY() >= grid.getWorldHeight()) {
            return null;
        }

        return StartItem.create(map, slot, at.getWorldX(), at.getWorldY());
    }

    /**
     * Creates the starts a click sets: the start of the chosen player at the pointer and, for each image of the chosen symmetry, the start of
     * the next player at the image of its place, as long as there are players.
     */
    private @NotNull List<@NotNull MapItem> createStarts(@NotNull MapPointer at) {
        EditorMap map = this.getSession().getMap();
        GridTopology grid = map.getTileGrid();
        Symmetry symmetry = this.getSession().getOptions().getSymmetry();
        int slot = this.getSession().getOptions().getPlayer();
        StartItem first = this.createStart(at, slot);
        List<MapItem> starts = new ArrayList<>();

        if (first == null) {
            return starts;
        }

        starts.add(first);

        int count = Math.min(symmetry.getImageCount(grid.getWorldWidth(), grid.getWorldHeight()), map.getNeutralSlot());

        for (int image = 1; image < count; image++) {
            float[] place = symmetry.findImage(image, first.getX(), first.getY(), grid.getWorldWidth(), grid.getWorldHeight());
            StartItem other = this.createStart(new MapPointer(place[0], place[1], at.getScreenX(), at.getScreenY(), at.getZoom(), false, false),
                                               (slot + image) % map.getNeutralSlot());

            if (other != null) {
                starts.add(other);
            }
        }

        return starts;
    }

    /**
     * Takes a left press on the map.
     *
     * @param pointer the pointer
     */
    @Override
    public void press(@NotNull MapPointer pointer) {
        List<MapItem> starts = this.createStarts(pointer);

        if (!starts.isEmpty()) {
            this.getSession().change(() -> starts.forEach(start -> start.addTo(this.getSession().getMap())));
            this.getSession().select(starts);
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
     * Sets the tool's marks of the map view.
     *
     * @param marks the marks, cleared before
     */
    @Override
    public void mark(EditorView.@NotNull Marks marks) {
        MapPointer current = this.pointer;

        if (current == null) {
            return;
        }

        for (MapItem item : this.createStarts(current)) {
            StartItem start = (StartItem) item;

            marks.setStart(start.getStart().getSlotIndex(), start.getStart().getX(), start.getStart().getY());
        }
    }
}
