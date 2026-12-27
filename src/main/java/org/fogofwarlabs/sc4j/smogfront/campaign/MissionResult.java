package org.fogofwarlabs.sc4j.smogfront.campaign;

import org.fogofwarlabs.sc4j.smogfront.computer.ComputerLevel;
import org.fogofwarlabs.sc4j.smogfront.trigger.CarriedValues;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Holds what the progress of a campaign keeps of a mission that is done.
 */
public final class MissionResult {
    private final @NotNull ComputerLevel difficulty;
    private final @NotNull CarriedValues values;
    private final @Nullable String nextMission;

    /**
     * Creates a {@link MissionResult} instance.
     *
     * @param difficulty  the hardest difficulty the mission was won at
     * @param values      the values the mission carries on
     * @param nextMission the id of the mission the triggers chose to go on with, or {@code null} for none
     */
    public MissionResult(@NotNull ComputerLevel difficulty, @NotNull CarriedValues values, @Nullable String nextMission) {
        this.difficulty  = difficulty;
        this.values      = values;
        this.nextMission = nextMission;
    }

    /**
     * @return the hardest difficulty the mission was won at
     */
    public @NotNull ComputerLevel getDifficulty() {
        return this.difficulty;
    }

    /**
     * @return the values the mission carries on
     */
    public @NotNull CarriedValues getValues() {
        return this.values;
    }

    /**
     * @return the id of the mission the triggers chose to go on with, or {@code null} for none
     */
    public @Nullable String getNextMission() {
        return this.nextMission;
    }
}
