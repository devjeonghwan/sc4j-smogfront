package org.fogofwarlabs.sc4j.smogfront.editor.item;

import org.fogofwarlabs.sc4j.engine.map.StartLocation;
import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorMap;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Represents the start location of a player, which stands at the centre of a cell. A map has one start for each player at most: adding a start
 * puts it in the place of the player's former start.
 */
public final class StartItem extends MapItem {
    /**
     * Creates a {@link StartItem} instance of a player at the centre of the cell that holds a world position, kept inside the map.
     *
     * @param map  the map
     * @param slot the player's slot
     * @param x    the world x
     * @param y    the world y
     * @return the created {@link StartItem} instance
     */
    public static @NotNull StartItem create(@NotNull EditorMap map, int slot, float x, float y) {
        GridTopology grid = map.getTileGrid();
        int column = ItemListUtils.clamp((int) Math.floor(x / grid.getCellWidth()), 0, grid.getColumnCount() - 1);
        int row = ItemListUtils.clamp((int) Math.floor(y / grid.getCellHeight()), 0, grid.getRowCount() - 1);

        return new StartItem(new StartLocation(slot, column * grid.getCellWidth() + grid.getCellWidth() / 2,
                                               row * grid.getCellHeight() + grid.getCellHeight() / 2));
    }

    private final @NotNull StartLocation start;

    /**
     * Creates a {@link StartItem} instance.
     *
     * @param start the start location
     */
    public StartItem(@NotNull StartLocation start) {
        this.start = start;
    }


    /**
     * @return the start location
     */
    public @NotNull StartLocation getStart() {
        return this.start;
    }

    /**
     * @return the value of the map's list the item wraps
     */
    @Override
    public @NotNull Object getValue() {
        return this.start;
    }

    /**
     * Returns the kind of the item on a map.
     *
     * @param map the map
     * @return the kind
     */
    @Override
    public @NotNull ItemKind getKind(@NotNull EditorMap map) {
        return ItemKind.START;
    }

    /**
     * @return the world x of the item's centre
     */
    @Override
    public float getX() {
        return this.start.getX();
    }

    /**
     * @return the world y of the item's centre
     */
    @Override
    public float getY() {
        return this.start.getY();
    }


    /**
     * Returns the rectangle the item covers, where a click selects it.
     *
     * @param map   the map
     * @param sizes the sizes of units and pictures
     * @return the rectangle in world units
     */
    @Override
    public @NotNull WorldArea measure(@NotNull EditorMap map, @NotNull ItemSizes sizes) {
        float half = ItemSizes.HALL_CELLS * map.getTileGrid().getCellWidth() / 2f;

        return new WorldArea(this.start.getX() - half, this.start.getY() - half, this.start.getX() + half, this.start.getY() + half);
    }

    /**
     * Tells whether the map holds the item's value.
     *
     * @param map the map
     * @return {@code true} if the map holds it, {@code false} otherwise
     */
    @Override
    public boolean isIn(@NotNull EditorMap map) {
        return ItemListUtils.holds(map.getStartLocations(), this.start);
    }

    /**
     * Creates the item moved by a distance, kept inside the map.
     *
     * @param map       the map
     * @param distanceX the distance across in world units
     * @param distanceY the distance down in world units
     * @return the moved item, a new value
     */
    @Override
    public @NotNull MapItem moveBy(@NotNull EditorMap map, int distanceX, int distanceY) {
        return create(map, this.start.getSlotIndex(), this.start.getX() + distanceX, this.start.getY() + distanceY);
    }

    /**
     * Creates the start of another player at the same place.
     *
     * @param slot the slot of the player
     * @return the start
     */
    public @NotNull StartItem withSlot(int slot) {
        return new StartItem(new StartLocation(slot, this.start.getX(), this.start.getY()));
    }

    /**
     * Adds the item's value to the map.
     *
     * @param map the map
     */
    @Override
    public void addTo(@NotNull EditorMap map) {
        List<StartLocation> starts = new ArrayList<>();

        for (StartLocation held : map.getStartLocations()) {
            if (held.getSlotIndex() != this.start.getSlotIndex()) {
                starts.add(held);
            }
        }

        starts.add(this.start);
        starts.sort(Comparator.comparingInt(StartLocation::getSlotIndex));

        map.setStartLocations(starts);
    }

    /**
     * Removes the item's value from the map.
     *
     * @param map the map
     */
    @Override
    public void removeFrom(@NotNull EditorMap map) {
        map.setStartLocations(ItemListUtils.copyWithout(map.getStartLocations(), this.start));
    }

    /**
     * Puts another start in the place of this one; a start the other start's player had before goes away.
     *
     * @param map  the map
     * @param with the start that takes the place
     */
    @Override
    public void replaceIn(@NotNull EditorMap map, @NotNull MapItem with) {
        StartLocation next = ((StartItem) with).start;
        List<StartLocation> starts = new ArrayList<>();

        for (StartLocation held : map.getStartLocations()) {
            if (held == this.start) {
                starts.add(next);
            } else if (held.getSlotIndex() != next.getSlotIndex()) {
                starts.add(held);
            }
        }

        starts.sort(Comparator.comparingInt(StartLocation::getSlotIndex));

        map.setStartLocations(starts);
    }
}
