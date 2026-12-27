package org.fogofwarlabs.sc4j.smogfront.map;

import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Holds one decal of a map ({@link MapDecals}): a picture of the pack lying flat on the ground under the units, centred on a world position at
 * a scale, which neither blocks nor takes part in the game.
 */
public final class MapDecal {
    /**
     * The scale of a decal drawn at one world unit per picture pixel, in percent.
     */
    public static final int NATURAL_SCALE = 100;

    private final @NotNull ResourceKey picture;
    private final int x;
    private final int y;
    private final int scale;

    /**
     * Creates a {@link MapDecal} instance.
     *
     * @param picture the key of the picture in the pack
     * @param x       the world x of the centre
     * @param y       the world y of the centre
     * @param scale   the world units per picture pixel in percent, {@value #NATURAL_SCALE} for one
     */
    public MapDecal(@NotNull ResourceKey picture, int x, int y, int scale) {
        this.picture = picture;
        this.x       = x;
        this.y       = y;
        this.scale   = scale;
    }

    /**
     * @return the key of the picture in the pack
     */
    public @NotNull ResourceKey getPicture() {
        return this.picture;
    }

    /**
     * @return the world x of the centre
     */
    public int getX() {
        return this.x;
    }

    /**
     * @return the world y of the centre
     */
    public int getY() {
        return this.y;
    }

    /**
     * @return the world units per picture pixel in percent, {@value #NATURAL_SCALE} for one
     */
    public int getScale() {
        return this.scale;
    }


    /**
     * Indicates whether some other object is "equal to" this one.
     * <p>
     * Two decals are equal when their pictures, positions and scales are equal.
     *
     * @param other the reference object with which to compare
     * @return {@code true} if this object is the same as the other argument, {@code false} otherwise
     */
    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof MapDecal decal && this.picture.equals(decal.picture) &&
               this.x == decal.x && this.y == decal.y && this.scale == decal.scale;
    }

    /**
     * Returns a hash code value for the object.
     *
     * @return a hash code value for this object
     */
    @Override
    public int hashCode() {
        return Objects.hash(this.picture, this.x, this.y, this.scale);
    }
}
