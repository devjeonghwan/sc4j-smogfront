package org.fogofwarlabs.sc4j.smogfront.client;

import org.fogofwarlabs.sc4j.smogfront.content.FrameMuzzle;
import org.jetbrains.annotations.NotNull;

/**
 * Holds a muzzle of a unit as the unit was drawn last ({@link ModuleUnitLayer#findMuzzle}): its projected point, its direction on the screen and
 * whether the unit's picture hides it. It is reused for one muzzle after the other.
 */
public final class UnitMuzzle {
    private float x;
    private float y;
    private double angle;

    private boolean hidden;
    private boolean shot;

    /**
     * Creates a {@link UnitMuzzle} instance at the origin that points up.
     */
    public UnitMuzzle() {
        this.x     = 0;
        this.y     = 0;
        this.angle = 0;

        this.hidden = false;
        this.shot   = false;
    }

    /**
     * @return the projected x of the muzzle
     */
    public float getX() {
        return this.x;
    }

    /**
     * @return the projected y of the muzzle
     */
    public float getY() {
        return this.y;
    }

    /**
     * @return the direction the muzzle points in on the screen, as an angle in radians clockwise from up
     */
    public double getAngle() {
        return this.angle;
    }

    /**
     * @return {@code true} if the muzzle lies behind the unit, whose picture hides it, {@code false} otherwise
     */
    public boolean isHidden() {
        return this.hidden;
    }

    /**
     * @return {@code true} if the drawn frame shows the unit shooting, {@code false} otherwise
     */
    public boolean isShot() {
        return this.shot;
    }


    /**
     * Sets the muzzle to that of a drawn frame.
     *
     * @param frame   the muzzles of the frame
     * @param index   the index of the muzzle
     * @param anchorX the projected x of the anchor of the frame
     * @param anchorY the projected y of the anchor of the frame
     * @param scale   the projected units of a texel
     */
    void set(@NotNull FrameMuzzle frame, int index, float anchorX, float anchorY, float scale) {
        this.x     = anchorX + frame.getX(index) * scale;
        this.y     = anchorY + frame.getY(index) * scale;
        this.angle = Math.toRadians(frame.getDirection(index));

        this.hidden = frame.isHidden(index);
        this.shot   = frame.isShot();
    }
}
