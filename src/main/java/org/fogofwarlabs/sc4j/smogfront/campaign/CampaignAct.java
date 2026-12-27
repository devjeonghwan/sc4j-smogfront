package org.fogofwarlabs.sc4j.smogfront.campaign;

import org.fogofwarlabs.sc4j.engine.content.type.Faction;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Holds an act of a campaign: missions played one after another as one faction.
 */
public final class CampaignAct {
    private final @NotNull String id;
    private final @NotNull MapText name;
    private final @NotNull Faction faction;

    private final @NotNull List<@NotNull CampaignMission> missions;

    /**
     * Creates a {@link CampaignAct} instance.
     *
     * @param id       the id, one of its kind in the campaign
     * @param name     the name
     * @param faction  the faction whose look the act has, and which the person plays on a map that leaves the faction open
     * @param missions the missions in order
     */
    public CampaignAct(@NotNull String id, @NotNull MapText name, @NotNull Faction faction, @NotNull List<@NotNull CampaignMission> missions) {
        this.id      = id;
        this.name    = name;
        this.faction = faction;

        this.missions = List.copyOf(missions);
    }

    /**
     * @return the id of the act in its campaign
     */
    public @NotNull String getId() {
        return this.id;
    }

    /**
     * @return the name
     */
    public @NotNull MapText getName() {
        return this.name;
    }

    /**
     * @return the faction whose look the act has, and which the person plays on a map that leaves the faction open
     */
    public @NotNull Faction getFaction() {
        return this.faction;
    }

    /**
     * @return the missions in order
     */
    public @NotNull List<@NotNull CampaignMission> getMissions() {
        return this.missions;
    }
}
