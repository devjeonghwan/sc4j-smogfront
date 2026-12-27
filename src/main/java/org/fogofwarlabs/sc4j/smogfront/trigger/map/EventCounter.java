package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Holds an event counter of a custom map: each event of a kind, filtered by unit type, by player and by location, adds one to a variable.
 * <p>
 * The player of an event is the owner of the unit, the player credited with a kill, or the player who finished a research. A variable held for
 * each player counts for the player of the event; a variable held once counts every event that passes the filters.
 */
public final class EventCounter {
    /**
     * The player slot filter that lets the events of every player pass.
     */
    public static final int ANY_SLOT = -1;

    /**
     * Tells which events a counter counts.
     */
    public enum Event {
        /**
         * A unit of the player died.
         */
        DEATHS("deaths"),
        /**
         * A unit the player is credited with killing died.
         */
        KILLS("kills"),
        /**
         * A unit of the player came into the location.
         */
        ENTRIES("entries"),
        /**
         * A building of the player was completed.
         */
        CONSTRUCTIONS("constructions"),
        /**
         * A research of the player was completed.
         */
        RESEARCH("research");

        /**
         * Finds the event of a name in a map file.
         *
         * @param name the name
         * @return the event, or {@code null} if no event has the name
         */
        public static @Nullable Event find(@NotNull String name) {
            for (Event event : values()) {
                if (event.mapName.equals(name)) {
                    return event;
                }
            }

            return null;
        }


        private final @NotNull String mapName;

        Event(@NotNull String mapName) {
            this.mapName = mapName;
        }

        /**
         * @return the name of the event in a map file
         */
        public @NotNull String getMapName() {
            return this.mapName;
        }
    }


    private final @NotNull TriggerVariable variable;
    private final @NotNull Event event;

    private final @Nullable UnitType unitType;
    private final int slotIndex;
    private final @Nullable String location;

    /**
     * Creates an {@link EventCounter} instance.
     *
     * @param variable  the variable the counter adds to
     * @param event     the events the counter counts
     * @param unitType  the unit type of the counted units, or {@code null} for every type
     * @param slotIndex the slot index of the player of the counted events, or {@link #ANY_SLOT}
     * @param location  the name of the location of the map the units come into, needed by {@link Event#ENTRIES} and ignored otherwise
     */
    public EventCounter(@NotNull TriggerVariable variable, @NotNull Event event,
                        @Nullable UnitType unitType, int slotIndex, @Nullable String location) {
        this.variable = variable;
        this.event    = event;

        this.unitType  = unitType;
        this.slotIndex = slotIndex;
        this.location  = location;
    }

    /**
     * @return the variable the counter adds to
     */
    public @NotNull TriggerVariable getVariable() {
        return this.variable;
    }

    /**
     * @return the events the counter counts
     */
    public @NotNull Event getEvent() {
        return this.event;
    }

    /**
     * @return the unit type of the counted units, or {@code null} for every type
     */
    public @Nullable UnitType getUnitType() {
        return this.unitType;
    }

    /**
     * @return the slot index of the player of the counted events, or {@link #ANY_SLOT}
     */
    public int getSlotIndex() {
        return this.slotIndex;
    }

    /**
     * @return the name of the location of the map the units come into, or {@code null} for none
     */
    public @Nullable String getLocation() {
        return this.location;
    }
}
