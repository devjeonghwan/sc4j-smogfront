package org.fogofwarlabs.sc4j.smogfront.campaign;

import org.fogofwarlabs.sc4j.engine.game.MapReference;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.jetbrains.annotations.NotNull;

/**
 * Holds a mission of a campaign: a custom map with a name, a short summary and the rule that opens it.
 */
public final class CampaignMission {
    private final @NotNull String id;

    private final @NotNull MapText name;
    private final @NotNull MapText summary;

    private final @NotNull MapReference map;
    private final @NotNull MissionUnlock unlock;

    /**
     * Creates a {@link CampaignMission} instance.
     *
     * @param id      the id, one of its kind in the campaign, under which the progress keeps the mission and triggers name it
     * @param name    the name
     * @param summary the short summary
     * @param map     the reference of the map
     * @param unlock  the rule that opens the mission
     */
    public CampaignMission(@NotNull String id, @NotNull MapText name, @NotNull MapText summary, @NotNull MapReference map,
                           @NotNull MissionUnlock unlock) {
        this.id = id;

        this.name    = name;
        this.summary = summary;

        this.map    = map;
        this.unlock = unlock;
    }

    /**
     * @return the id of the mission in its campaign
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
     * @return the short summary
     */
    public @NotNull MapText getSummary() {
        return this.summary;
    }

    /**
     * @return the reference of the map
     */
    public @NotNull MapReference getMap() {
        return this.map;
    }

    /**
     * @return the rule that opens the mission
     */
    public @NotNull MissionUnlock getUnlock() {
        return this.unlock;
    }

    /**
     * @return the id of the mission, for diagnostics
     */
    @Override
    public @NotNull String toString() {
        return this.id;
    }
}
