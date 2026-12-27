package org.fogofwarlabs.sc4j.smogfront.editor.item;

import org.fogofwarlabs.sc4j.engine.content.definition.UnitProperties;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.content.value.Footprint;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.engine.resource.ResourceTypes;
import org.fogofwarlabs.sc4j.engine.resource.graphics.Picture;
import org.fogofwarlabs.sc4j.smogfront.content.SmogfrontContent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Gives the sizes of what stands on a map in world units: a building covers its footprint, another unit a small square, a decal its picture at
 * its scale and a start the cells of a town hall. The sizes of decal pictures are read from the pack once.
 */
public final class ItemSizes {
    /**
     * The cells along each side of the base at a start location.
     */
    public static final int HALL_CELLS = 5;

    private static final float UNIT_HALF_SIZE = 16;
    private static final float DECAL_HALF_SIZE = 24;

    private static final float PERCENT = 100;
    private static final float HALF = 0.5f;

    private final @NotNull SmogfrontContent content;
    private final @NotNull Map<@NotNull ResourceKey, float @NotNull []> pictures;

    /**
     * Creates an {@link ItemSizes} instance.
     *
     * @param content the game's content
     */
    public ItemSizes(@NotNull SmogfrontContent content) {
        this.content  = content;
        this.pictures = new HashMap<>();
    }


    /**
     * Returns the footprint of a unit type in cells.
     *
     * @param type the type
     * @return the footprint, or {@code null} for a unit that is no building
     */
    public @Nullable Footprint findFootprint(@NotNull UnitType type) {
        Footprint footprint = this.content.findValue(type, UnitProperties.FOOTPRINT);

        return footprint != null && !footprint.isEmpty() ? footprint : null;
    }

    /**
     * Returns half the width a unit covers.
     *
     * @param type      the type
     * @param cellWidth the width of a cell
     * @return half the width in world units
     */
    public float getHalfWidth(@NotNull UnitType type, int cellWidth) {
        Footprint footprint = this.findFootprint(type);

        return footprint != null ? footprint.getWidth() * cellWidth * HALF : UNIT_HALF_SIZE;
    }

    /**
     * Returns half the height a unit covers.
     *
     * @param type       the type
     * @param cellHeight the height of a cell
     * @return half the height in world units
     */
    public float getHalfHeight(@NotNull UnitType type, int cellHeight) {
        Footprint footprint = this.findFootprint(type);

        return footprint != null ? footprint.getHeight() * cellHeight * HALF : UNIT_HALF_SIZE;
    }

    /**
     * Returns half the width and half the height a decal picture covers at the natural scale.
     *
     * @param picture the key of the picture
     * @return half the width and half the height in world units
     */
    public float @NotNull [] getDecalHalfSize(@NotNull ResourceKey picture) {
        float[] size = this.pictures.get(picture);

        if (size == null) {
            size = this.readDecalHalfSize(picture);

            this.pictures.put(picture, size);
        }

        return size;
    }

    /**
     * Returns half the width and half the height a decal picture covers at a scale.
     *
     * @param picture the key of the picture
     * @param scale   the scale in percent
     * @return half the width and half the height in world units
     */
    public float @NotNull [] getDecalHalfSize(@NotNull ResourceKey picture, int scale) {
        float[] natural = this.getDecalHalfSize(picture);

        return new float[]{natural[0] * scale / PERCENT, natural[1] * scale / PERCENT};
    }

    private float @NotNull [] readDecalHalfSize(@NotNull ResourceKey key) {
        try {
            Picture picture = this.content.getPack().load(ResourceTypes.PICTURE, key);

            return new float[]{picture.getWidth() * HALF, picture.getHeight() * HALF};
        } catch (IOException | RuntimeException exception) {
            return new float[]{DECAL_HALF_SIZE, DECAL_HALF_SIZE};
        }
    }
}
