package org.fogofwarlabs.sc4j.smogfront.client.campaign;

import org.fogofwarlabs.sc4j.engine.app.ClientScene;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.game.PlayerOutcome;
import org.fogofwarlabs.sc4j.smogfront.campaign.CampaignMission;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.menu.GameExit;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.computer.ComputerLevel;
import org.fogofwarlabs.sc4j.smogfront.trigger.CarriedValues;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerPresentation;
import org.fogofwarlabs.sc4j.smogfront.trigger.action.NextMissionAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Returns from the game of a mission to the mission list. A won mission is done as soon as the game is decided, with the values it carries on and
 * the mission its triggers chose; the outcome screen then offers Continue, which shows the briefing of the next mission, if there is one. Any
 * other outcome changes no progress and offers Retry, which starts the mission again at the same difficulty.
 */
public final class MissionExit implements GameExit {
    private final @NotNull SmogfrontClient shared;
    private final @NotNull MissionLauncher launcher;

    private final @NotNull CampaignMission mission;
    private final @NotNull ComputerLevel difficulty;

    /**
     * Creates a {@link MissionExit} instance.
     *
     * @param shared     the shared services of the game's scenes
     * @param launcher   changes to the scenes of the campaign
     * @param mission    the mission of the game
     * @param difficulty the difficulty the mission is played at
     */
    public MissionExit(@NotNull SmogfrontClient shared, @NotNull MissionLauncher launcher,
                       @NotNull CampaignMission mission, @NotNull ComputerLevel difficulty) {
        this.shared   = shared;
        this.launcher = launcher;

        this.mission    = mission;
        this.difficulty = difficulty;
    }

    /**
     * @return the scene a game that is left, or that cannot be opened, returns to: a new mission list
     */
    @Override
    public @NotNull ClientScene getScene() {
        return this.launcher.createMissionList();
    }

    /**
     * Hears that the game of a person was decided, once, in the frame that shows the last tick of the game.
     * <p>
     * Marks a won mission done in the progress of the campaign.
     *
     * @param game    the game
     * @param outcome the outcome of the team of the person at this machine
     */
    @Override
    public void onDecided(@NotNull Game game, @NotNull PlayerOutcome outcome) {
        if (outcome != PlayerOutcome.VICTORY) {
            return;
        }

        NextMissionAction next = game.getSystem(TriggerPresentation.KEY).getNextMission();

        this.launcher.getPlay().complete(this.mission, this.difficulty, CarriedValues.take(game), next != null ? next.getMission() : null);
    }

    /**
     * Returns the choices of the outcome screen, after {@link #onDecided}.
     *
     * @param outcome the outcome of the team of the person at this machine, or {@code null} for an observer and for a game that ended without one
     * @return the choices from left to right, at least one; the last one is the default, the first one is taken with Escape
     */
    @Override
    public @NotNull List<@NotNull Choice> getChoices(@Nullable PlayerOutcome outcome) {
        List<Choice> choices = new ArrayList<>();
        CampaignMission next = this.launcher.getPlay().findNext(this.mission);

        choices.add(new Choice(GameText.CAMPAIGN_MISSION_LIST, () -> this.shared.getClient().getScenes().replace(this.getScene())));

        if (outcome != PlayerOutcome.VICTORY) {
            choices.add(new Choice(GameText.CAMPAIGN_RETRY, () -> this.launcher.startMission(this.mission, this.difficulty)));
        } else if (next != null) {
            choices.add(new Choice(GameText.OUTCOME_CONTINUE, () -> this.launcher.showBriefing(this.getScene(), next, this.difficulty)));
        }

        return choices;
    }
}
