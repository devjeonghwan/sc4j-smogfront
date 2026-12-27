package org.fogofwarlabs.sc4j.smogfront.campaign;

import org.fogofwarlabs.sc4j.base.log.Logger;
import org.fogofwarlabs.sc4j.smogfront.computer.ComputerLevel;
import org.fogofwarlabs.sc4j.smogfront.trigger.CarriedValues;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.List;

/**
 * Plays a campaign for one person: tells which missions are open and what a mission starts with, takes the missions that were won, and keeps
 * the progress in a {@link CampaignProgressStore} after every change. A progress that cannot be kept stays for this run and gives a line of the
 * log.
 */
public final class CampaignPlay {
    private static final @NotNull Logger LOGGER = Logger.of(CampaignPlay.class);

    private final @NotNull Campaign campaign;
    private final @NotNull CampaignProgressStore store;

    private @NotNull CampaignProgress progress;

    /**
     * Creates a {@link CampaignPlay} instance with the progress the store keeps.
     *
     * @param campaign the campaign
     * @param store    keeps the progress
     */
    public CampaignPlay(@NotNull Campaign campaign, @NotNull CampaignProgressStore store) {
        this.campaign = campaign;
        this.store    = store;

        this.progress = store.load(campaign.getId());
    }

    /**
     * @return the campaign
     */
    public @NotNull Campaign getCampaign() {
        return this.campaign;
    }

    /**
     * @return the progress
     */
    public @NotNull CampaignProgress getProgress() {
        return this.progress;
    }


    /**
     * Tests whether a mission is done.
     *
     * @param mission the mission
     * @return {@code true} if the mission was won, {@code false} otherwise
     */
    public boolean isDone(@NotNull CampaignMission mission) {
        return this.progress.findResult(mission.getId()) != null;
    }

    /**
     * Tests whether a mission can be played: it is done, its rule opens it ({@link MissionUnlock#isOpen}), or a mission that is done chose it.
     *
     * @param mission the mission
     * @return {@code true} if the mission can be played, {@code false} otherwise
     */
    public boolean isOpen(@NotNull CampaignMission mission) {
        if (this.isDone(mission) || mission.getUnlock().isOpen(id -> this.progress.findResult(id) != null)) {
            return true;
        }

        for (MissionResult result : this.progress.getResults().values()) {
            if (mission.getId().equals(result.getNextMission())) {
                return true;
            }
        }

        return false;
    }

    /**
     * Returns the values a mission starts with: those the missions before it in the campaign carry on, the values of a later mission over those of
     * an earlier one.
     *
     * @param mission the mission
     * @return the values
     */
    public @NotNull CarriedValues getStartValues(@NotNull CampaignMission mission) {
        CarriedValues values = CarriedValues.EMPTY;

        for (CampaignMission earlier : this.campaign.getMissions()) {
            MissionResult result = this.progress.findResult(earlier.getId());

            if (earlier == mission) {
                break;
            }

            if (result != null) {
                values = values.with(result.getValues());
            }
        }

        return values;
    }

    /**
     * Finds the mission the campaign goes on with after a mission: the one its triggers chose, else the first open mission after it.
     *
     * @param mission the mission
     * @return the next mission, or {@code null} if no open mission follows
     */
    public @Nullable CampaignMission findNext(@NotNull CampaignMission mission) {
        MissionResult result = this.progress.findResult(mission.getId());
        String chosen = result != null ? result.getNextMission() : null;
        List<CampaignMission> missions = this.campaign.getMissions();

        if (chosen != null) {
            return this.campaign.findMission(chosen);
        }

        for (CampaignMission later : missions.subList(missions.indexOf(mission) + 1, missions.size())) {
            if (this.isOpen(later)) {
                return later;
            }
        }

        return null;
    }

    /**
     * Notes that a mission starts, as the mission and the difficulty played last.
     *
     * @param mission    the mission
     * @param difficulty the difficulty
     */
    public void start(@NotNull CampaignMission mission, @NotNull ComputerLevel difficulty) {
        this.change(this.progress.withLastMission(mission.getId(), difficulty));
    }

    /**
     * Notes that a mission was won. A mission won before keeps its hardest difficulty and gets the new values and the new choice.
     * A next mission the campaign does not have counts as none and gives a line of the log.
     *
     * @param mission     the mission
     * @param difficulty  the difficulty it was won at
     * @param values      the values the mission carries on
     * @param nextMission the id of the mission the triggers chose to go on with, or {@code null} for none
     */
    public void complete(@NotNull CampaignMission mission, @NotNull ComputerLevel difficulty, @NotNull CarriedValues values,
                         @Nullable String nextMission) {
        MissionResult before = this.progress.findResult(mission.getId());
        ComputerLevel hardest = before != null && before.getDifficulty().compareTo(difficulty) > 0 ? before.getDifficulty() : difficulty;
        String chosen = nextMission;

        if (chosen != null && this.campaign.findMission(chosen) == null) {
            LOGGER.warning("CAMPAIGN {0}: THE MISSION {1} CHOSE THE UNKNOWN MISSION {2}", this.campaign.getId(), mission.getId(), chosen);

            chosen = null;
        }

        this.change(this.progress.withResult(mission.getId(), new MissionResult(hardest, values, chosen)));
    }

    private void change(@NotNull CampaignProgress changed) {
        this.progress = changed;

        try {
            this.store.save(this.campaign.getId(), changed);
        } catch (IOException exception) {
            LOGGER.warning("CAMPAIGN PROGRESS NOT SAVED: {0}", exception.getMessage());
        }
    }
}
