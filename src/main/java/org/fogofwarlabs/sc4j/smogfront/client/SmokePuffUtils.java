package org.fogofwarlabs.sc4j.smogfront.client;

import org.fogofwarlabs.sc4j.engine.client.world.particle.ParticleSheet;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.engine.resource.ResourceProvider;
import org.fogofwarlabs.sc4j.engine.resource.ResourceTypes;
import org.fogofwarlabs.sc4j.engine.resource.graphics.Picture;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * Reads the sheet of puffs that the smoke, the dust and the fire of the game are made of.
 */
public final class SmokePuffUtils {
    /**
     * The resource key of the picture of the puffs: one kind of puff per row, each column the puff turned a step further.
     */
    public static final @NotNull ResourceKey PICTURE = ResourceKey.of("effects/smoke-puffs");
    /**
     * The width and height of a puff in the picture in pixels.
     */
    public static final int CELL_SIZE = 96;

    /**
     * Reads the sheet of the puffs, whose frames are every kind of puff in every turn, so that a random frame is a random puff in a random turn.
     *
     * @param pack the game's pack
     * @return the created {@link ParticleSheet} instance
     * @throws IOException if the picture cannot be read
     */
    public static @NotNull ParticleSheet read(@NotNull ResourceProvider pack) throws IOException {
        Picture picture = pack.load(ResourceTypes.PICTURE, PICTURE);

        return new ParticleSheet(picture, picture.getWidth() / CELL_SIZE, picture.getHeight() / CELL_SIZE);
    }

    private SmokePuffUtils() {
    }
}
