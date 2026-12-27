package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Tells who controls a player slot of a custom map.
 */
public enum MapPlayerController {
    /**
     * A person takes the slot.
     */
    HUMAN("human"),
    /**
     * A person takes the slot, and the map controls it through its triggers if nobody does.
     */
    HUMAN_OR_COMPUTER("human-or-computer"),
    /**
     * The map controls the slot through its triggers.
     */
    COMPUTER("computer");

    /**
     * Finds the controller of a name in a map file.
     *
     * @param name the name
     * @return the controller, or {@code null} if no controller has the name
     */
    public static @Nullable MapPlayerController find(@NotNull String name) {
        for (MapPlayerController controller : values()) {
            if (controller.mapName.equals(name)) {
                return controller;
            }
        }

        return null;
    }


    private final @NotNull String mapName;

    MapPlayerController(@NotNull String mapName) {
        this.mapName = mapName;
    }

    /**
     * @return {@code true} if a person can take the slot, {@code false} otherwise
     */
    public boolean isSeatable() {
        return this != COMPUTER;
    }

    /**
     * @return the name of the controller in a map file
     */
    public @NotNull String getMapName() {
        return this.mapName;
    }
}
