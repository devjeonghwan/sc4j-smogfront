package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Tells how a map is played.
 */
public enum MapMode {
    /**
     * A melee map: the game's rules decide the game and the map's own triggers are not run.
     */
    MELEE("melee"),
    /**
     * A custom map: only the map's own triggers decide the game.
     */
    CUSTOM("custom");

    /**
     * Finds the mode of a name in a map file.
     *
     * @param name the name
     * @return the mode, or {@code null} if no mode has the name
     */
    public static @Nullable MapMode find(@NotNull String name) {
        for (MapMode mode : values()) {
            if (mode.mapName.equals(name)) {
                return mode;
            }
        }

        return null;
    }


    private final @NotNull String mapName;

    MapMode(@NotNull String mapName) {
        this.mapName = mapName;
    }

    /**
     * @return the name of the mode in a map file
     */
    public @NotNull String getMapName() {
        return this.mapName;
    }
}
