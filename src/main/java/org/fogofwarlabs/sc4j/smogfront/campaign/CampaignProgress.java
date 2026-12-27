package org.fogofwarlabs.sc4j.smogfront.campaign;

import org.fogofwarlabs.sc4j.smogfront.computer.ComputerLevel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Holds what a person has done of a campaign: the results of the missions that are done, and the mission and the difficulty played last. A
 * change makes a new progress.
 */
public final class CampaignProgress {
    /**
     * The progress of a campaign nobody has played.
     */
    public static final @NotNull CampaignProgress EMPTY = new CampaignProgress(Map.of(), null, ComputerLevel.NORMAL);

    private final @NotNull Map<@NotNull String, @NotNull MissionResult> results;

    private final @Nullable String lastMission;
    private final @NotNull ComputerLevel difficulty;

    /**
     * Creates a {@link CampaignProgress} instance.
     *
     * @param results     the results of the missions that are done, by their ids
     * @param lastMission the id of the mission played last, or {@code null} for none
     * @param difficulty  the difficulty played last
     */
    public CampaignProgress(@NotNull Map<@NotNull String, @NotNull MissionResult> results, @Nullable String lastMission,
                            @NotNull ComputerLevel difficulty) {
        this.results = Collections.unmodifiableMap(new LinkedHashMap<>(results));

        this.lastMission = lastMission;
        this.difficulty  = difficulty;
    }

    /**
     * @return the results of the missions that are done, by their ids, in the order they were won first
     */
    public @NotNull Map<@NotNull String, @NotNull MissionResult> getResults() {
        return this.results;
    }

    /**
     * @return the id of the mission played last, or {@code null} for none
     */
    public @Nullable String getLastMission() {
        return this.lastMission;
    }

    /**
     * @return the difficulty played last
     */
    public @NotNull ComputerLevel getDifficulty() {
        return this.difficulty;
    }


    /**
     * Finds the result of a mission.
     *
     * @param missionId the id of the mission
     * @return the result, or {@code null} if the mission is not done
     */
    public @Nullable MissionResult findResult(@NotNull String missionId) {
        return this.results.get(missionId);
    }

    /**
     * Returns the progress with a mission done.
     *
     * @param missionId the id of the mission
     * @param result    the result, which replaces an earlier one
     * @return the changed progress
     */
    public @NotNull CampaignProgress withResult(@NotNull String missionId, @NotNull MissionResult result) {
        Map<String, MissionResult> changed = new LinkedHashMap<>(this.results);

        changed.put(missionId, result);

        return new CampaignProgress(changed, this.lastMission, this.difficulty);
    }

    /**
     * Returns the progress with another mission played last.
     *
     * @param missionId the id of the mission
     * @param level     the difficulty
     * @return the changed progress
     */
    public @NotNull CampaignProgress withLastMission(@NotNull String missionId, @NotNull ComputerLevel level) {
        return new CampaignProgress(this.results, missionId, level);
    }
}
