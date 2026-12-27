package org.fogofwarlabs.sc4j.smogfront.content;

import org.fogofwarlabs.sc4j.engine.resource.graphics.FrameProperty;
import org.jetbrains.annotations.NotNull;

/**
 * Holds the muzzles of a frame of a sprite sheet, the first one the one a shot leaves: where each lies in texels from the sheet's anchor, the
 * direction it points in on the screen, whether the picture hides it, and, for a frame of a sheet that shows a shot, how long after the shot it
 * fires.
 */
public final class FrameMuzzle {
    /**
     * The numbers of each muzzle: its x, its y, its direction in degrees clockwise from up, and {@code 1} if the picture hides it.
     */
    public static final int VALUE_COUNT = 4;

    /**
     * A frame without a muzzle.
     */
    public static final @NotNull FrameMuzzle NONE = new FrameMuzzle(new int[0], new int[0]);
    /**
     * The muzzles of the frames of a sprite sheet, {@link #NONE} by default.
     */
    public static final @NotNull FrameProperty<FrameMuzzle> PROPERTY = new FrameProperty<>("muzzle", FrameMuzzle.class, NONE);

    private static final int DIRECTION_OFFSET = 2;
    private static final int HIDDEN_OFFSET = 3;

    private final int @NotNull [] values;
    private final int @NotNull [] delays;

    /**
     * Creates a {@link FrameMuzzle} instance.
     *
     * @param values the {@value #VALUE_COUNT} numbers of each muzzle in turn, copied
     * @param delays the ticks from the shot until each muzzle fires, copied, or an empty array for a frame that shows no shot
     */
    public FrameMuzzle(int @NotNull [] values, int @NotNull [] delays) {
        this.values = values.clone();
        this.delays = delays.clone();
    }

    /**
     * @return the number of muzzles of the frame
     */
    public int getCount() {
        return this.values.length / VALUE_COUNT;
    }

    /**
     * Returns the x of a muzzle from the anchor.
     *
     * @param index the index of the muzzle
     * @return the x in texels
     */
    public int getX(int index) {
        return this.values[index * VALUE_COUNT];
    }

    /**
     * Returns the y of a muzzle from the anchor.
     *
     * @param index the index of the muzzle
     * @return the y in texels
     */
    public int getY(int index) {
        return this.values[index * VALUE_COUNT + 1];
    }

    /**
     * Returns the direction a muzzle points in on the screen.
     *
     * @param index the index of the muzzle
     * @return the direction in degrees clockwise from up
     */
    public int getDirection(int index) {
        return this.values[index * VALUE_COUNT + DIRECTION_OFFSET];
    }

    /**
     * Checks whether the picture of the frame hides a muzzle.
     *
     * @param index the index of the muzzle
     * @return {@code true} if the muzzle lies behind the model, {@code false} otherwise
     */
    public boolean isHidden(int index) {
        return this.values[index * VALUE_COUNT + HIDDEN_OFFSET] != 0;
    }

    /**
     * @return {@code true} if the frame belongs to a sheet that shows a shot, whose muzzles have delays, {@code false} otherwise
     */
    public boolean isShot() {
        return this.delays.length > 0;
    }

    /**
     * Returns how long after a shot a muzzle fires.
     *
     * @param index the index of the muzzle
     * @return the delay in ticks, {@code 0} for a frame that shows no shot
     */
    public int getDelay(int index) {
        return index < this.delays.length ? this.delays[index] : 0;
    }
}
