package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.PlayerSelector;
import org.fogofwarlabs.sc4j.engine.trigger.RunningTrigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.cheat.CheatSystem;
import org.fogofwarlabs.sc4j.smogfront.cheat.MapReveal;
import org.jetbrains.annotations.NotNull;

/**
 * Shows the whole map to every player of a group or hides it again ({@link CheatSystem#setReveal}).
 */
public final class RevealMapAction implements TriggerAction {
    private final @NotNull PlayerSelector player;
    private final @NotNull MapReveal reveal;

    /**
     * Creates a {@link RevealMapAction} instance.
     *
     * @param player the players
     * @param reveal what the players are shown, {@link MapReveal#NONE} to hide the map again
     */
    public RevealMapAction(@NotNull PlayerSelector player, @NotNull MapReveal reveal) {
        this.player = player;
        this.reveal = reveal;
    }

    /**
     * @return the players
     */
    public @NotNull PlayerSelector getPlayer() {
        return this.player;
    }

    /**
     * @return what the players are shown, {@link MapReveal#NONE} if the action hides the map again
     */
    public @NotNull MapReveal getReveal() {
        return this.reveal;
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
        CheatSystem reveals = game.getSystem(CheatSystem.KEY);

        for (int index = 0; index < game.getPlayerCount(); index++) {
            Player player = game.getPlayer(index);

            if (this.player.selects(context, player)) {
                reveals.setReveal(player, this.reveal);
            }
        }

        return true;
    }
}
