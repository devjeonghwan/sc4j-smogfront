package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.PlayerSelector;
import org.fogofwarlabs.sc4j.engine.trigger.RunningTrigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerPresentation;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the objectives every player of a group sees in the objectives panel, or clears them ({@link TriggerPresentation#setObjectives}).
 */
public final class ObjectivesAction implements TriggerAction {
    private final @NotNull PlayerSelector player;
    private final @Nullable MapText text;

    /**
     * Creates an {@link ObjectivesAction} instance.
     *
     * @param player the players whose objectives change
     * @param text   the objectives, one per line, or {@code null} to clear them
     */
    public ObjectivesAction(@NotNull PlayerSelector player, @Nullable MapText text) {
        this.player = player;
        this.text   = text;
    }

    /**
     * @return the players whose objectives change
     */
    public @NotNull PlayerSelector getPlayer() {
        return this.player;
    }

    /**
     * @return the objectives, one per line, or {@code null} if the action clears them
     */
    public @Nullable MapText getText() {
        return this.text;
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
        TriggerPresentation presentation = game.getSystem(TriggerPresentation.KEY);

        for (int index = 0; index < game.getPlayerCount(); index++) {
            Player player = game.getPlayer(index);

            if (this.player.selects(context, player)) {
                presentation.setObjectives(player, this.text != null ? this : null);
            }
        }

        return true;
    }
}
