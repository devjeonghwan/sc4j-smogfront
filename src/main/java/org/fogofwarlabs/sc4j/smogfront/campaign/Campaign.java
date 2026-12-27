package org.fogofwarlabs.sc4j.smogfront.campaign;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Holds a campaign: acts of missions in the order they are played. The campaign never changes; what a person has done of it is a
 * {@link CampaignProgress}.
 */
public final class Campaign {
    private final @NotNull String id;

    private final @NotNull List<@NotNull CampaignAct> acts;
    private final @NotNull List<@NotNull CampaignMission> missions;

    /**
     * Creates a {@link Campaign} instance.
     *
     * @param id   the id, under which the progress of the campaign is kept
     * @param acts the acts in order
     */
    public Campaign(@NotNull String id, @NotNull List<@NotNull CampaignAct> acts) {
        List<CampaignMission> all = new ArrayList<>();

        for (CampaignAct act : acts) {
            all.addAll(act.getMissions());
        }

        this.id = id;

        this.acts     = List.copyOf(acts);
        this.missions = List.copyOf(all);
    }

    /**
     * @return the id under which the progress of the campaign is kept
     */
    public @NotNull String getId() {
        return this.id;
    }

    /**
     * @return the acts in order
     */
    public @NotNull List<@NotNull CampaignAct> getActs() {
        return this.acts;
    }

    /**
     * @return the missions of every act in order
     */
    public @NotNull List<@NotNull CampaignMission> getMissions() {
        return this.missions;
    }


    /**
     * Finds a mission.
     *
     * @param missionId the id of the mission
     * @return the mission, or {@code null} if the campaign has none of the id
     */
    public @Nullable CampaignMission findMission(@NotNull String missionId) {
        for (CampaignMission mission : this.missions) {
            if (mission.getId().equals(missionId)) {
                return mission;
            }
        }

        return null;
    }

    /**
     * Returns the act of a mission.
     *
     * @param mission the mission
     * @return the act
     * @throws IllegalArgumentException if the mission is not of the campaign
     */
    public @NotNull CampaignAct getAct(@NotNull CampaignMission mission) {
        for (CampaignAct act : this.acts) {
            if (act.getMissions().contains(mission)) {
                return act;
            }
        }

        throw Exceptions.newIllegalArgumentException("The campaign {0} has no mission {1}.", this.id, mission);
    }
}
