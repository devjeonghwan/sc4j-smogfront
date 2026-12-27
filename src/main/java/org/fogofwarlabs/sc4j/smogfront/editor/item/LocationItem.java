package org.fogofwarlabs.sc4j.smogfront.editor.item;

import org.fogofwarlabs.sc4j.engine.map.RectangleRegion;
import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorMap;
import org.jetbrains.annotations.NotNull;

/**
 * Represents a location of the map, a named rectangle the triggers refer to.
 */
public final class LocationItem extends MapItem {
    private final @NotNull RectangleRegion location;

    /**
     * Creates a {@link LocationItem} instance.
     *
     * @param location the location
     */
    public LocationItem(@NotNull RectangleRegion location) {
        this.location = location;
    }


    /**
     * @return the location
     */
    public @NotNull RectangleRegion getLocation() {
        return this.location;
    }

    /**
     * @return the value of the map's list the item wraps
     */
    @Override
    public @NotNull Object getValue() {
        return this.location;
    }

    /**
     * Returns the kind of the item on a map.
     *
     * @param map the map
     * @return the kind
     */
    @Override
    public @NotNull ItemKind getKind(@NotNull EditorMap map) {
        return ItemKind.LOCATION;
    }

    /**
     * @return the world x of the item's centre
     */
    @Override
    public float getX() {
        return (this.location.getLeft() + this.location.getRight()) / 2f;
    }

    /**
     * @return the world y of the item's centre
     */
    @Override
    public float getY() {
        return (this.location.getTop() + this.location.getBottom()) / 2f;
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
        return new WorldArea(this.location.getLeft(), this.location.getTop(), this.location.getRight(), this.location.getBottom());
    }

    /**
     * Tells whether the map holds the item's value.
     *
     * @param map the map
     * @return {@code true} if the map holds it, {@code false} otherwise
     */
    @Override
    public boolean isIn(@NotNull EditorMap map) {
        return ItemListUtils.holds(map.getLocations(), this.location);
    }

    /**
     * Creates the location moved by a distance, kept whole inside the map.
     *
     * @param map       the map
     * @param distanceX the distance across in world units
     * @param distanceY the distance down in world units
     * @return the moved location
     */
    @Override
    public @NotNull MapItem moveBy(@NotNull EditorMap map, int distanceX, int distanceY) {
        GridTopology grid = map.getTileGrid();
        int width = this.location.getRight() - this.location.getLeft();
        int height = this.location.getBottom() - this.location.getTop();
        int left = ItemListUtils.clamp(this.location.getLeft() + distanceX, 0, grid.getWorldWidth() - width);
        int top = ItemListUtils.clamp(this.location.getTop() + distanceY, 0, grid.getWorldHeight() - height);

        return new LocationItem(new RectangleRegion(this.location.getName(), left, top, left + width, top + height));
    }

    /**
     * Tells whether another item can be the image of this one under a symmetry of the map. A location has no image: each location has its own name
     * and use, so a change of one leaves the others.
     *
     * @param other the other item
     * @return always {@code false}
     */
    @Override
    public boolean matchesImage(@NotNull MapItem other) {
        return false;
    }

    /**
     * Creates the location with another name.
     *
     * @param name the name
     * @return the renamed location
     */
    public @NotNull LocationItem withName(@NotNull String name) {
        return new LocationItem(new RectangleRegion(name, this.location.getLeft(), this.location.getTop(),
                                                    this.location.getRight(), this.location.getBottom()));
    }

    /**
     * Creates the location with other edges, kept inside the map and at least one world unit wide and high.
     *
     * @param map    the map
     * @param left   the left edge
     * @param top    the top edge
     * @param width  the width
     * @param height the height
     * @return the location
     */
    public @NotNull LocationItem withArea(@NotNull EditorMap map, int left, int top, int width, int height) {
        GridTopology grid = map.getTileGrid();
        int shownWidth = ItemListUtils.clamp(width, 1, grid.getWorldWidth());
        int shownHeight = ItemListUtils.clamp(height, 1, grid.getWorldHeight());
        int shownLeft = ItemListUtils.clamp(left, 0, grid.getWorldWidth() - shownWidth);
        int shownTop = ItemListUtils.clamp(top, 0, grid.getWorldHeight() - shownHeight);

        return new LocationItem(new RectangleRegion(this.location.getName(), shownLeft, shownTop, shownLeft + shownWidth, shownTop + shownHeight));
    }

    /**
     * Adds the item's value to the map.
     *
     * @param map the map
     */
    @Override
    public void addTo(@NotNull EditorMap map) {
        map.setLocations(ItemListUtils.copyWith(map.getLocations(), this.location));
    }

    /**
     * Removes the item's value from the map.
     *
     * @param map the map
     */
    @Override
    public void removeFrom(@NotNull EditorMap map) {
        map.setLocations(ItemListUtils.copyWithout(map.getLocations(), this.location));
    }

    /**
     * Puts another item of the same kind in the place of this one in the map's list, keeping the order of the list.
     *
     * @param map  the map
     * @param with the new item
     */
    @Override
    public void replaceIn(@NotNull EditorMap map, @NotNull MapItem with) {
        map.setLocations(ItemListUtils.replace(map.getLocations(), this.location, ((LocationItem) with).location));
    }
}
