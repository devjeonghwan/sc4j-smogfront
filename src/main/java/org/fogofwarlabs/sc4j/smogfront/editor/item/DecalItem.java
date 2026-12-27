package org.fogofwarlabs.sc4j.smogfront.editor.item;

import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorMap;
import org.fogofwarlabs.sc4j.smogfront.map.MapDecal;
import org.jetbrains.annotations.NotNull;

/**
 * Represents a decal picture on the ground.
 */
public final class DecalItem extends MapItem {
    private final @NotNull MapDecal decal;

    /**
     * Creates a {@link DecalItem} instance.
     *
     * @param decal the decal
     */
    public DecalItem(@NotNull MapDecal decal) {
        this.decal = decal;
    }


    /**
     * @return the decal
     */
    public @NotNull MapDecal getDecal() {
        return this.decal;
    }

    /**
     * @return the value of the map's list the item wraps
     */
    @Override
    public @NotNull Object getValue() {
        return this.decal;
    }

    /**
     * Returns the kind of the item on a map.
     *
     * @param map the map
     * @return the kind
     */
    @Override
    public @NotNull ItemKind getKind(@NotNull EditorMap map) {
        return ItemKind.DECAL;
    }

    /**
     * @return the world x of the item's centre
     */
    @Override
    public float getX() {
        return this.decal.getX();
    }

    /**
     * @return the world y of the item's centre
     */
    @Override
    public float getY() {
        return this.decal.getY();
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
        float[] half = sizes.getDecalHalfSize(this.decal.getPicture(), this.decal.getScale());

        return new WorldArea(this.decal.getX() - half[0], this.decal.getY() - half[1], this.decal.getX() + half[0], this.decal.getY() + half[1]);
    }

    /**
     * Tells whether the map holds the item's value.
     *
     * @param map the map
     * @return {@code true} if the map holds it, {@code false} otherwise
     */
    @Override
    public boolean isIn(@NotNull EditorMap map) {
        return ItemListUtils.holds(map.getDecals(), this.decal);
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
        GridTopology grid = map.getTileGrid();
        int x = ItemListUtils.clamp(this.decal.getX() + distanceX, 0, grid.getWorldWidth() - 1);
        int y = ItemListUtils.clamp(this.decal.getY() + distanceY, 0, grid.getWorldHeight() - 1);

        return new DecalItem(new MapDecal(this.decal.getPicture(), x, y, this.decal.getScale()));
    }

    /**
     * Creates the decal with another picture.
     *
     * @param picture the key of the picture
     * @return the decal
     */
    public @NotNull DecalItem withPicture(@NotNull ResourceKey picture) {
        return new DecalItem(new MapDecal(picture, this.decal.getX(), this.decal.getY(), this.decal.getScale()));
    }

    /**
     * Creates the decal at another scale.
     *
     * @param scale the world units per picture pixel in percent
     * @return the decal
     */
    public @NotNull DecalItem withScale(int scale) {
        return new DecalItem(new MapDecal(this.decal.getPicture(), this.decal.getX(), this.decal.getY(), scale));
    }

    /**
     * Tells whether another item is a decal of the same picture and scale.
     *
     * @param other the other item
     * @return {@code true} if it can be the image, {@code false} otherwise
     */
    @Override
    public boolean matchesImage(@NotNull MapItem other) {
        return other instanceof DecalItem decal && decal.decal.getPicture().equals(this.decal.getPicture()) &&
               decal.decal.getScale() == this.decal.getScale();
    }

    /**
     * Adds the item's value to the map.
     *
     * @param map the map
     */
    @Override
    public void addTo(@NotNull EditorMap map) {
        map.setDecals(ItemListUtils.copyWith(map.getDecals(), this.decal));
    }

    /**
     * Removes the item's value from the map.
     *
     * @param map the map
     */
    @Override
    public void removeFrom(@NotNull EditorMap map) {
        map.setDecals(ItemListUtils.copyWithout(map.getDecals(), this.decal));
    }

    /**
     * Puts another item of the same kind in the place of this one in the map's list, keeping the order of the list.
     *
     * @param map  the map
     * @param with the new item
     */
    @Override
    public void replaceIn(@NotNull EditorMap map, @NotNull MapItem with) {
        map.setDecals(ItemListUtils.replace(map.getDecals(), this.decal, ((DecalItem) with).decal));
    }
}
