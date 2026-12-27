package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.fogofwarlabs.sc4j.engine.content.type.Faction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Holds a player slot of a custom map: who controls it, its faction, its force, its name, its start resources and whether it gets the start
 * units of its faction.
 */
public final class MapPlayer {
    /**
     * The start resources of a player that keeps the start resources of the game's rules.
     */
    public static final int RULES_START_RESOURCES = -1;

    private final int slotIndex;
    private final @NotNull MapPlayerController controller;

    private final @Nullable Faction faction;
    private final @Nullable MapForce force;
    private final @Nullable MapText name;

    private final int startResources;
    private final boolean startUnits;

    /**
     * Creates a {@link MapPlayer} instance.
     *
     * @param slotIndex      the slot index of the player
     * @param controller     who controls the slot
     * @param faction        the faction of the player, or {@code null} to let the person choose
     * @param force          the force of the player, or {@code null} for none
     * @param name           the name of the player, or {@code null} for the name of the person or of the faction
     * @param startResources the alloy the player starts with, or {@link #RULES_START_RESOURCES}
     * @param startUnits     whether the player gets the town hall and the start units of its faction on its start location
     */
    public MapPlayer(int slotIndex, @NotNull MapPlayerController controller,
                     @Nullable Faction faction, @Nullable MapForce force, @Nullable MapText name,
                     int startResources, boolean startUnits) {
        this.slotIndex  = slotIndex;
        this.controller = controller;

        this.faction = faction;
        this.force   = force;
        this.name    = name;

        this.startResources = startResources;
        this.startUnits     = startUnits;
    }

    /**
     * @return the slot index of the player
     */
    public int getSlotIndex() {
        return this.slotIndex;
    }

    /**
     * @return who controls the slot
     */
    public @NotNull MapPlayerController getController() {
        return this.controller;
    }

    /**
     * @return the faction of the player, or {@code null} to let the person choose
     */
    public @Nullable Faction getFaction() {
        return this.faction;
    }

    /**
     * @return the force of the player, or {@code null} for none
     */
    public @Nullable MapForce getForce() {
        return this.force;
    }

    /**
     * @return the name of the player, or {@code null} for the name of the person or of the faction
     */
    public @Nullable MapText getName() {
        return this.name;
    }

    /**
     * @return the alloy the player starts with, or {@link #RULES_START_RESOURCES}
     */
    public int getStartResources() {
        return this.startResources;
    }

    /**
     * @return {@code true} if the player gets the town hall and the start units of its faction, {@code false} otherwise
     */
    public boolean hasStartUnits() {
        return this.startUnits;
    }
}
