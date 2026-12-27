package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Holds what a map tells about itself: how it is played, its description, its author, and whether the game shows the economy: the resources
 * and supply at the top and the notices of finished units, buildings and research.
 */
public final class MapInfo {
    private final @NotNull MapMode mode;
    private final @Nullable MapText description;
    private final @NotNull String author;
    private final boolean economyShown;

    /**
     * Creates a {@link MapInfo} instance.
     *
     * @param mode         how the map is played
     * @param description  the description of the map, or {@code null} for none
     * @param author       the author of the map, empty for none
     * @param economyShown {@code true} if the game shows the economy, {@code false} for a map where it means nothing
     */
    public MapInfo(@NotNull MapMode mode, @Nullable MapText description, @NotNull String author, boolean economyShown) {
        this.mode         = mode;
        this.description  = description;
        this.author       = author;
        this.economyShown = economyShown;
    }

    /**
     * @return how the map is played
     */
    public @NotNull MapMode getMode() {
        return this.mode;
    }

    /**
     * @return the description of the map, or {@code null} for none
     */
    public @Nullable MapText getDescription() {
        return this.description;
    }

    /**
     * @return the author of the map, empty for none
     */
    public @NotNull String getAuthor() {
        return this.author;
    }

    /**
     * @return {@code true} if the game shows the economy, {@code false} otherwise
     */
    public boolean isEconomyShown() {
        return this.economyShown;
    }
}
