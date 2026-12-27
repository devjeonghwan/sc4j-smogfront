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

/**
 * Shows a text in the message panel of every player of a group ({@link TriggerPresentation#showMessage}).
 */
public final class MessageAction implements TriggerAction {
    private final @NotNull PlayerSelector player;
    private final @NotNull MapText text;

    /**
     * Creates a {@link MessageAction} instance.
     *
     * @param player the players who see the message
     * @param text   the text
     */
    public MessageAction(@NotNull PlayerSelector player, @NotNull MapText text) {
        this.player = player;
        this.text   = text;
    }

    /**
     * @return the players who see the message
     */
    public @NotNull PlayerSelector getPlayer() {
        return this.player;
    }

    /**
     * @return the text
     */
    public @NotNull MapText getText() {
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
                presentation.showMessage(player, this.text);
            }
        }

        return true;
    }
}
