package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.jetbrains.annotations.NotNull;

/**
 * Tells what a mark on the ground of a location says ({@link TriggerPresentation#markGround}).
 */
public enum GroundMark {
    /**
     * Something will happen here when the time of the mark is over.
     */
    WARNING("warning"),
    /**
     * A shell falls here when the time of the mark is over.
     */
    SHELL("shell"),
    /**
     * The place is deadly while the mark shows.
     */
    DANGER("danger"),
    /**
     * The place is safe while the mark shows.
     */
    SAFE("safe"),
    /**
     * The place belongs to a player, in whose colour the mark shows.
     */
    HELD("held");

    private final @NotNull String mapName;

    GroundMark(@NotNull String mapName) {
        this.mapName = mapName;
    }

    /**
     * @return the name of the mark in a map file
     */
    public @NotNull String getMapName() {
        return this.mapName;
    }
}
