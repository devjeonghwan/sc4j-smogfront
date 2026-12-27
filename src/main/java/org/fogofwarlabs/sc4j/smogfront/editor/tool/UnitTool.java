package org.fogofwarlabs.sc4j.smogfront.editor.tool;

import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.map.PreplacedUnit;
import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorMap;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorSession;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorTool;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorView;
import org.fogofwarlabs.sc4j.smogfront.editor.item.ItemSizes;
import org.fogofwarlabs.sc4j.smogfront.editor.item.MapItem;
import org.fogofwarlabs.sc4j.smogfront.editor.item.UnitItem;
import org.fogofwarlabs.sc4j.smogfront.editor.item.WorldArea;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Places units of the chosen type for the chosen player, or with {@link #createObjects} map objects of the neutral slot. A building stands on
 * whole cells and does not fit over another building; another unit stands on the walk cells, or anywhere with shift. A husk holds its alloy.
 */
public final class UnitTool extends PlacementTool {
    private static final @NotNull String HUSK_NAME = "husk";
    private static final int HUSK_AMOUNT = 3000;

    /**
     * Creates a {@link UnitTool} instance that places the units of players.
     *
     * @param session the session the tool works on
     * @return the created {@link UnitTool} instance
     */
    public static @NotNull UnitTool createUnits(@NotNull EditorSession session) {
        return new UnitTool(session, false);
    }

    /**
     * Creates a {@link UnitTool} instance that places map objects.
     *
     * @param session the session the tool works on
     * @return the created {@link UnitTool} instance
     */
    public static @NotNull UnitTool createObjects(@NotNull EditorSession session) {
        return new UnitTool(session, true);
    }


    private final boolean objects;

    private UnitTool(@NotNull EditorSession session, boolean objects) {
        super(session);

        this.objects = objects;
    }


    /**
     * @return the tool this class does
     */
    @Override
    public @NotNull EditorTool getKind() {
        return this.objects ? EditorTool.OBJECTS : EditorTool.UNITS;
    }


    /**
     * Creates what a click at the pointer places.
     *
     * @param at the pointer
     * @return the item, or {@code null} if nothing is chosen or the pointer lies outside the map
     */
    @Override
    protected @Nullable MapItem createItem(@NotNull MapPointer at) {
        EditorSession session = this.getSession();
        EditorMap map = session.getMap();
        GridTopology grid = map.getTileGrid();
        UnitType type = this.objects ? session.getOptions().getObjectType() : session.getOptions().getUnitType();
        float x = at.getWorldX();
        float y = at.getWorldY();

        if (type == null || x < 0 || y < 0 || x >= grid.getWorldWidth() || y >= grid.getWorldHeight()) {
            return null;
        }

        int owner = this.objects ? map.getNeutralSlot() : Math.clamp(session.getOptions().getPlayer(), 0, map.getNeutralSlot() - 1);
        boolean husk = this.objects && type.getId().getName().equals(HUSK_NAME);
        PreplacedUnit unit = husk ? new PreplacedUnit(type, owner, 0, 0, session.getContent().getAlloy(), HUSK_AMOUNT)
                                  : new PreplacedUnit(type, owner, 0, 0);
        int placedX = at.isShiftDown() || session.getSizes().findFootprint(type) != null ? Math.round(x) : this.snapToWalkStep(x);
        int placedY = at.isShiftDown() || session.getSizes().findFootprint(type) != null ? Math.round(y) : this.snapToWalkStep(y);
        UnitItem item = session.createItem(unit);

        return session.createItem(item.withPlace(map, placedX, placedY));
    }

    /**
     * Tells whether an item fits where it stands: a building does not fit over another building.
     *
     * @param item the item
     * @return {@code true} if it fits, {@code false} otherwise
     */
    @Override
    protected boolean fits(@NotNull MapItem item) {
        EditorSession session = this.getSession();
        EditorMap map = session.getMap();
        ItemSizes sizes = session.getSizes();

        if (!(item instanceof UnitItem unit) || sizes.findFootprint(unit.getUnit().getType()) == null) {
            return true;
        }

        WorldArea area = item.measure(map, sizes);

        for (PreplacedUnit placed : map.getUnits()) {
            if (sizes.findFootprint(placed.getType()) != null && session.createItem(placed).measure(map, sizes).overlaps(area)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Sets the tool's marks of the map view.
     *
     * @param marks the marks, cleared before
     */
    @Override
    public void mark(EditorView.@NotNull Marks marks) {
        for (MapItem ghost : this.createGhosts()) {
            if (ghost instanceof UnitItem unit) {
                marks.setGhost(unit.getUnit());
                marks.setGhostBlocked(!this.fits(ghost));
            }
        }
    }
}
