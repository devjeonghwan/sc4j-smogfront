package org.fogofwarlabs.sc4j.smogfront.editor.item;

import org.fogofwarlabs.sc4j.smogfront.editor.EditorMap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Represents one thing that stands on an edited map and can be selected, moved, copied and removed: a unit, a decal, a start location or a
 * location. An item wraps one value of the map's lists; two items are equal if they wrap the same value object, so that equal values at the
 * same place stay apart.
 */
public abstract class MapItem {
    /**
     * Creates a {@link MapItem} instance.
     */
    protected MapItem() {
    }


    /**
     * @return the value of the map's list the item wraps
     */
    public abstract @NotNull Object getValue();

    /**
     * Returns the kind of the item on a map.
     *
     * @param map the map
     * @return the kind
     */
    public abstract @NotNull ItemKind getKind(@NotNull EditorMap map);

    /**
     * @return the world x of the item's centre
     */
    public abstract float getX();

    /**
     * @return the world y of the item's centre
     */
    public abstract float getY();

    /**
     * @return {@code true} if the item stands on whole cells, so that it moves a cell at a time, {@code false} otherwise
     */
    public boolean isOnCells() {
        return false;
    }


    /**
     * Returns the rectangle the item covers, where a click selects it.
     *
     * @param map   the map
     * @param sizes the sizes of units and pictures
     * @return the rectangle in world units
     */
    public abstract @NotNull WorldArea measure(@NotNull EditorMap map, @NotNull ItemSizes sizes);

    /**
     * Tells whether the map holds the item's value.
     *
     * @param map the map
     * @return {@code true} if the map holds it, {@code false} otherwise
     */
    public abstract boolean isIn(@NotNull EditorMap map);

    /**
     * Creates the item moved by a distance, kept inside the map.
     *
     * @param map       the map
     * @param distanceX the distance across in world units
     * @param distanceY the distance down in world units
     * @return the moved item, a new value
     */
    public abstract @NotNull MapItem moveBy(@NotNull EditorMap map, int distanceX, int distanceY);

    /**
     * Tells whether another item can be the image of this one under a symmetry of the map: an item of the same sort, such as a unit of the
     * same type or a decal of the same picture.
     *
     * @param other the other item
     * @return {@code true} if it can be the image, {@code false} otherwise
     */
    public boolean matchesImage(@NotNull MapItem other) {
        return other.getClass() == this.getClass();
    }

    /**
     * Creates the item moved to a place, kept inside the map as {@link #moveBy} keeps it.
     *
     * @param map the map
     * @param x   the world x of the item's place
     * @param y   the world y of the item's place
     * @return the moved item
     */
    public final @NotNull MapItem moveTo(@NotNull EditorMap map, int x, int y) {
        return this.moveBy(map, x - Math.round(this.getX()), y - Math.round(this.getY()));
    }

    /**
     * Adds the item's value to the map.
     *
     * @param map the map
     */
    public abstract void addTo(@NotNull EditorMap map);

    /**
     * Removes the item's value from the map.
     *
     * @param map the map
     */
    public abstract void removeFrom(@NotNull EditorMap map);

    /**
     * Puts another item of the same kind in the place of this one in the map's list, keeping the order of the list.
     *
     * @param map  the map
     * @param with the new item
     */
    public abstract void replaceIn(@NotNull EditorMap map, @NotNull MapItem with);


    /**
     * @param other the object to compare with
     * @return {@code true} if the other object is an item of the same value object, {@code false} otherwise
     */
    @Override
    public final boolean equals(@Nullable Object other) {
        return other instanceof MapItem item && item.getValue() == this.getValue();
    }

    /**
     * @return the identity hash of the value
     */
    @Override
    public final int hashCode() {
        return System.identityHashCode(this.getValue());
    }
}
