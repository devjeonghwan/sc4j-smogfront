package org.fogofwarlabs.sc4j.smogfront.turret;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.base.json.JsonObjectReader;
import org.fogofwarlabs.sc4j.engine.content.property.PropertyReadContext;
import org.fogofwarlabs.sc4j.smogfront.content.SmogfrontUnitProperties;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * Describes the turret of a unit type: a gun that turns on the hull of the unit toward its target, at a turn rate of its own, while the hull
 * keeps its heading.
 * <p>
 * The turret turns about its pivot, a point on the hull given in world units ahead of and to the right of the position of the unit along the
 * heading of the hull. The module of the unit type ({@link SmogfrontUnitProperties#MODULE}) is the picture of the turret; the shadow of the
 * turret is a sprite sheet of its own, drawn under the hull.
 */
public final class TurretMount {
    /**
     * The mount of a unit type without turret.
     */
    public static final @NotNull TurretMount NONE = new TurretMount(0, 0, 0, "");

    /**
     * Reads the turret of a unit type from a data file: an object with {@code turnRate} (the steps of the direction resolution of the game the
     * turret turns per tick, at least {@code 1}), {@code forward} and {@code side} (the pivot ahead of and to the right of the position of the
     * unit, in world units; {@code 0} by default) and {@code shadow} (the resource id of the sprite sheet of the shadow of the turret; none by
     * default).
     *
     * @param value    the parsed JSON value
     * @param location the location of the value, for diagnostics
     * @param context  resolves content ids; not used
     * @return the turret
     * @throws IOException if the value is no such object
     */
    public static @NotNull TurretMount read(@NotNull Object value, @NotNull String location, @NotNull PropertyReadContext context) throws IOException {
        JsonObjectReader object = JsonObjectReader.of(value, location);
        int turnRate = object.getInt("turnRate");
        String shadow = "";

        if (turnRate < 1) {
            throw Exceptions.newIOException("{0}: invalid turn rate {1}.", object.getLocation("turnRate"), turnRate);
        }

        if (object.has("shadow")) {
            shadow = SmogfrontUnitProperties.readSheet(object.getText("shadow"), object.getLocation("shadow"), context);
        }

        return new TurretMount(turnRate, object.getInt("forward", 0), object.getInt("side", 0), shadow);
    }


    private final int turnRate;

    private final int forward;
    private final int side;

    private final @NotNull String shadow;

    /**
     * Creates a {@link TurretMount} instance.
     *
     * @param turnRate the steps the turret turns per tick, {@code 0} for no turret
     * @param forward  the distance of the pivot ahead of the position of the unit, in world units
     * @param side     the distance of the pivot to the right of the position of the unit, in world units
     * @param shadow   the resource id of the sprite sheet of the shadow of the turret, empty for none
     */
    public TurretMount(int turnRate, int forward, int side, @NotNull String shadow) {
        this.turnRate = turnRate;

        this.forward = forward;
        this.side    = side;

        this.shadow = shadow;
    }

    /**
     * @return {@code true} if the mount has a turret, {@code false} for the mount of a unit type without turret
     */
    public boolean isTurret() {
        return this.turnRate > 0;
    }

    /**
     * @return the steps of the direction resolution of the game the turret turns per tick, {@code 0} for no turret
     */
    public int getTurnRate() {
        return this.turnRate;
    }

    /**
     * @return the distance of the pivot ahead of the position of the unit along the heading of the hull, in world units
     */
    public int getForward() {
        return this.forward;
    }

    /**
     * @return the distance of the pivot to the right of the position of the unit across the heading of the hull, in world units
     */
    public int getSide() {
        return this.side;
    }

    /**
     * @return the resource id of the sprite sheet of the shadow of the turret, empty for none
     */
    public @NotNull String getShadow() {
        return this.shadow;
    }
}
