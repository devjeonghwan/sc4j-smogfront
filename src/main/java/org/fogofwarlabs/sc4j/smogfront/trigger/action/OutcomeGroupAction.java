package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.game.GameOutcome;
import org.fogofwarlabs.sc4j.engine.game.PlayerOutcome;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.PlayerSelector;
import org.fogofwarlabs.sc4j.engine.trigger.RunningTrigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.trigger.CustomMapUtils;
import org.jetbrains.annotations.NotNull;

/**
 * Decides the game of every player of a group that still plays: victory, defeat or draw.
 */
public final class OutcomeGroupAction implements TriggerAction {
    private final @NotNull PlayerSelector player;
    private final @NotNull PlayerOutcome outcome;

    /**
     * Creates an {@link OutcomeGroupAction} instance.
     *
     * @param player  the players whose game is decided
     * @param outcome the outcome
     */
    public OutcomeGroupAction(@NotNull PlayerSelector player, @NotNull PlayerOutcome outcome) {
        this.player  = player;
        this.outcome = outcome;
    }

    /**
     * @return the players whose game is decided
     */
    public @NotNull PlayerSelector getPlayer() {
        return this.player;
    }

    /**
     * @return the outcome
     */
    public @NotNull PlayerOutcome getOutcome() {
        return this.outcome;
    }


    /**
     * Runs the action for the player whose triggers run.
     *
     * @param context the context of the evaluation
     * @param trigger the running trigger
     * @return {@code true}: the action finishes at once
     */
    @Override
    public boolean execute(@NotNull TriggerContext context, @NotNull RunningTrigger trigger) {
        Game game = context.getGame();
        GameOutcome outcomes = game.getOutcome();

        for (int index = 0; index < game.getPlayerCount(); index++) {
            Player player = game.getPlayer(index);

            if (this.player.selects(context, player) && outcomes.getParticipants().contains(player) &&
                outcomes.getOutcome(player) == PlayerOutcome.PLAYING) {
                outcomes.decide(player, this.outcome);
            }
        }

        CustomMapUtils.settleMapPlayers(game);

        return true;
    }
}
