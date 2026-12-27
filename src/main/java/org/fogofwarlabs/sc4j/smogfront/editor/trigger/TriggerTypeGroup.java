package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Groups the condition and action types in the list that adds one, by what they are about. A type no group names belongs to {@link #OTHER}.
 */
public enum TriggerTypeGroup {
    /**
     * Conditions that always or never hold.
     */
    BASIC("always", "never"),
    /**
     * Game time, timers and the countdown.
     */
    TIME("elapsed-ticks", "timer", "countdown", "set-timer", "pause-timer", "resume-timer", "wait", "pause-game", "resume-game"),
    /**
     * Units: counts, kills, deaths, named units, and what happens to units.
     */
    UNITS("unit-count", "unit-count-most", "unit-count-least", "visible-unit-count", "kills", "deaths", "owner-of", "unit-health", "create-units",
          "remove-units", "kill-units", "give-units", "order-units", "modify-units", "select-units"),
    /**
     * Players: who plays them, resources, relations, opponents and computer players.
     */
    PLAYERS("opponents-defeated", "controller", "difficulty", "resource-amount", "set-resource", "set-relation", "share-vision", "computer"),
    /**
     * Variables and switches.
     */
    VALUES("variable", "switch", "variable-most", "variable-least", "set-variable", "randomize-variable"),
    /**
     * The map: smog and locations.
     */
    MAP("smog-level", "set-smog", "move-location", "reveal-map", "mark-ground"),
    /**
     * The end of the game and the next mission.
     */
    GAME_END("victory", "defeat", "draw", "set-next-mission"),
    /**
     * What players see and hear.
     */
    DISPLAY("display-message", "transmission", "objectives", "leaderboard", "hide-leaderboard", "show-countdown", "hide-countdown", "center-view",
            "minimap-ping", "play-sound", "show-effect", "show-label"),
    /**
     * The run of the trigger and notes.
     */
    FLOW("repeat-trigger", "comment"),
    /**
     * Every other type.
     */
    OTHER;

    /**
     * Finds the group of a type.
     *
     * @param type the name of the type in map files
     * @return the group, {@link #OTHER} for a type no group names
     */
    public static @NotNull TriggerTypeGroup of(@NotNull String type) {
        for (TriggerTypeGroup group : values()) {
            if (group.types.contains(type)) {
                return group;
            }
        }

        return OTHER;
    }


    private final @NotNull List<@NotNull String> types;

    TriggerTypeGroup(@NotNull String @NotNull ... types) {
        this.types = List.of(types);
    }


    /**
     * @return the names of the types of the group, in map files
     */
    public @NotNull List<@NotNull String> getTypes() {
        return this.types;
    }
}
