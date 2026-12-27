package org.fogofwarlabs.sc4j.smogfront.client.campaign;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.app.ClientScene;
import org.fogofwarlabs.sc4j.engine.game.ControllerKind;
import org.fogofwarlabs.sc4j.engine.game.GameSetup;
import org.fogofwarlabs.sc4j.engine.game.PlayerSlot;
import org.fogofwarlabs.sc4j.engine.map.MapModel;
import org.fogofwarlabs.sc4j.smogfront.campaign.CampaignMission;
import org.fogofwarlabs.sc4j.smogfront.campaign.CampaignPlay;
import org.fogofwarlabs.sc4j.smogfront.client.GameScene;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.menu.CustomGameUtils;
import org.fogofwarlabs.sc4j.smogfront.client.run.LocalRun;
import org.fogofwarlabs.sc4j.smogfront.computer.ComputerLevel;
import org.fogofwarlabs.sc4j.smogfront.trigger.CustomMapUtils;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.CustomMapData;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Changes between the scenes of the campaign: the mission list ({@link CampaignScene}), the briefing of a mission ({@link BriefingScene}) and the
 * game of a mission.
 */
public final class MissionLauncher {
    private final @NotNull SmogfrontClient shared;
    private final @NotNull ClientScene title;

    /**
     * Creates a {@link MissionLauncher} instance.
     *
     * @param shared the shared services of the game's scenes, with the campaign
     * @param title  the title, which the mission list returns to
     */
    public MissionLauncher(@NotNull SmogfrontClient shared, @NotNull ClientScene title) {
        this.shared = shared;
        this.title  = title;
    }

    /**
     * @return the campaign as the person at this machine plays it
     */
    public @NotNull CampaignPlay getPlay() {
        return this.shared.getCampaign();
    }

    /**
     * @return the title, which the mission list returns to
     */
    public @NotNull ClientScene getTitle() {
        return this.title;
    }


    /**
     * Returns the data of the map of a mission.
     *
     * @param mission the mission
     * @return the data
     * @throws IllegalStateException if the map is not a custom map
     */
    public @NotNull CustomMapData getData(@NotNull CampaignMission mission) {
        CustomMapData data = CustomMapUtils.findData(this.getMap(mission));

        if (data == null) {
            throw Exceptions.newIllegalStateException("The map of the mission {0} is not a custom map.", mission);
        }

        return data;
    }

    private @NotNull MapModel getMap(@NotNull CampaignMission mission) {
        return this.shared.getMaps().getCatalog().require(mission.getMap());
    }

    /**
     * Creates a mission list that shows the mission to play next.
     *
     * @return the created {@link CampaignScene} instance
     */
    public @NotNull CampaignScene createMissionList() {
        return new CampaignScene(this.shared, this);
    }

    /**
     * Changes to the briefing of a mission, or starts the mission if its map has none.
     *
     * @param list       the mission list the briefing returns to
     * @param mission    the mission
     * @param difficulty the difficulty the mission is played at
     */
    public void showBriefing(@NotNull ClientScene list, @NotNull CampaignMission mission, @NotNull ComputerLevel difficulty) {
        if (this.getData(mission).getBriefing().getSteps().isEmpty()) {
            this.startMission(mission, difficulty);

            return;
        }

        this.shared.getClient().getScenes().replace(new BriefingScene(this.shared, this, list, mission, difficulty));
    }

    /**
     * Starts the game of a mission through the loading screen: the person in the first person slot of the map, the values earlier missions carry
     * on and the difficulty in the setup. The mission becomes the one played last.
     *
     * @param mission    the mission
     * @param difficulty the difficulty the mission is played at
     */
    public void startMission(@NotNull CampaignMission mission, @NotNull ComputerLevel difficulty) {
        CampaignPlay play = this.getPlay();
        CustomMapData data = this.getData(mission);
        List<PlayerSlot> slots = CustomMapUtils.createSlots(data, ControllerKind.HUMAN, play.getCampaign().getAct(mission).getFaction());
        GameSetup setup = this.shared.getGames().createMissionSetup(mission.getMap(), slots, difficulty, play.getStartValues(mission),
                                                                    this.shared.getClient().getTime());
        GameScene game = new GameScene(this.shared, new MissionExit(this.shared, this, mission, difficulty), new LocalRun(this.shared, setup));

        play.start(mission, difficulty);

        this.shared.getClient().getScenes().replace(CustomGameUtils.createLoadingScene(this.shared, game, this.getMap(mission), data, slots));
    }
}
