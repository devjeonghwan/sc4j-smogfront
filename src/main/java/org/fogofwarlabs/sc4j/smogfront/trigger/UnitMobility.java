package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.game.system.GameSystem;
import org.fogofwarlabs.sc4j.engine.game.system.SystemKey;
import org.jetbrains.annotations.NotNull;

/**
 * Keeps how a map changed the way units move: their top speed, in percent of the speed the other rules give them, and whether they pass the
 * units in their way.
 */
public interface UnitMobility extends GameSystem {
    /**
     * The key of the unit mobility of a game.
     */
    @NotNull SystemKey<UnitMobility> KEY = SystemKey.of("smogfront.unit-mobility", UnitMobility.class);
    /**
     * The speed of a unit the map did not change, in percent.
     */
    int NORMAL_SPEED = 100;
    /**
     * The highest speed a map can give a unit, in percent.
     */
    int MAXIMUM_SPEED = 400;

    /**
     * Returns the speed of a unit.
     *
     * @param unit the unit
     * @return the speed in percent, {@link #NORMAL_SPEED} for a unit the map did not change
     */
    int getSpeed(@NotNull Unit unit);

    /**
     * Changes the top speed of a unit until it is changed again or the unit leaves the game.
     *
     * @param unit    the unit
     * @param percent the speed in percent, clamped to {@code 1} to {@link #MAXIMUM_SPEED}
     */
    void setSpeed(@NotNull Unit unit, int percent);

    /**
     * Tests whether a unit passes the units in its way.
     *
     * @param unit the unit
     * @return {@code true} if the unit passes them, {@code false} otherwise
     */
    boolean isPassing(@NotNull Unit unit);

    /**
     * Lets a unit pass the units in its way and be passed by them while it moves, structures excepted, until it is changed again or the unit
     * leaves the game. A unit under it makes room when it stands.
     *
     * @param unit    the unit
     * @param passing {@code true} to pass units, {@code false} for the usual collision
     */
    void setPassing(@NotNull Unit unit, boolean passing);
}
