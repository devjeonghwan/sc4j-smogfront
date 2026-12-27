package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.content.type.SoundType;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.PlayerSelector;
import org.fogofwarlabs.sc4j.engine.trigger.RunningTrigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerPresentation;
import org.jetbrains.annotations.NotNull;

/**
 * Plays a sound for every player of a group ({@link TriggerPresentation#playSound}).
 */
public final class PlaySoundAction implements TriggerAction {
    private final @NotNull PlayerSelector player;
    private final @NotNull SoundType sound;

    /**
     * Creates a {@link PlaySoundAction} instance.
     *
     * @param player the players who hear the sound
     * @param sound  the sound
     */
    public PlaySoundAction(@NotNull PlayerSelector player, @NotNull SoundType sound) {
        this.player = player;
        this.sound  = sound;
    }

    /**
     * @return the players who hear the sound
     */
    public @NotNull PlayerSelector getPlayer() {
        return this.player;
    }

    /**
     * @return the sound
     */
    public @NotNull SoundType getSound() {
        return this.sound;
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
                presentation.playSound(player, this.sound);
            }
        }

        return true;
    }
}
