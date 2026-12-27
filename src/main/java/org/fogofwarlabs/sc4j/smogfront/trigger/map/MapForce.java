package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.jetbrains.annotations.NotNull;

/**
 * Holds a force of a custom map: a named group of players that are allies of each other.
 */
public final class MapForce {
    private final int number;
    private final @NotNull MapText name;

    private final boolean alliedVictory;
    private final boolean sharedVision;

    /**
     * Creates a {@link MapForce} instance.
     *
     * @param number        the number of the force, from {@code 1} in the order of the map file
     * @param name          the name of the force
     * @param alliedVictory whether the players of the force win together
     * @param sharedVision  whether the players of the force share their vision
     */
    public MapForce(int number, @NotNull MapText name, boolean alliedVictory, boolean sharedVision) {
        this.number = number;
        this.name   = name;

        this.alliedVictory = alliedVictory;
        this.sharedVision  = sharedVision;
    }

    /**
     * @return the number of the force, from {@code 1} in the order of the map file
     */
    public int getNumber() {
        return this.number;
    }

    /**
     * @return the name of the force
     */
    public @NotNull MapText getName() {
        return this.name;
    }

    /**
     * @return {@code true} if the players of the force win together, {@code false} otherwise
     */
    public boolean isAlliedVictory() {
        return this.alliedVictory;
    }

    /**
     * @return {@code true} if the players of the force share their vision, {@code false} otherwise
     */
    public boolean isSharedVision() {
        return this.sharedVision;
    }

    /**
     * @return the number of the force, for diagnostics
     */
    @Override
    public @NotNull String toString() {
        return "force " + this.number;
    }
}
