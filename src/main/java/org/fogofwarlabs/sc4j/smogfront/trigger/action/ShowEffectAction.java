package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.content.type.SoundType;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.map.RectangleRegion;
import org.fogofwarlabs.sc4j.engine.map.WorldRegion;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.PlayerSelector;
import org.fogofwarlabs.sc4j.engine.trigger.RunningTrigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerEffect;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerPresentation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Shows an effect at the centre of a location to every player of a group, with a sound that is heard near it
 * ({@link TriggerPresentation#showEffect}).
 */
public final class ShowEffectAction implements TriggerAction {
    private final @NotNull PlayerSelector player;
    private final @NotNull WorldRegion region;
    private final @NotNull TriggerEffect effect;
    private final @Nullable SoundType sound;

    /**
     * Creates a {@link ShowEffectAction} instance.
     *
     * @param player the players who see the effect
     * @param region the location
     * @param effect the effect
     * @param sound  the sound, or {@code null} for none
     */
    public ShowEffectAction(@NotNull PlayerSelector player, @NotNull WorldRegion region, @NotNull TriggerEffect effect, @Nullable SoundType sound) {
        this.player = player;
        this.region = region;
        this.effect = effect;
        this.sound  = sound;
    }

    /**
     * @return the players who see the effect
     */
    public @NotNull PlayerSelector getPlayer() {
        return this.player;
    }

    /**
     * @return the location
     */
    public @NotNull WorldRegion getRegion() {
        return this.region;
    }

    /**
     * @return the effect
     */
    public @NotNull TriggerEffect getEffect() {
        return this.effect;
    }

    /**
     * @return the sound, or {@code null} for none
     */
    public @Nullable SoundType getSound() {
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
        WorldRegion current = context.resolveRegion(this.region);

        if (this.player == PlayerSelector.ALL) {
            this.show(presentation, null, current);

            return true;
        }

        for (int index = 0; index < game.getPlayerCount(); index++) {
            Player player = game.getPlayer(index);

            if (this.player.selects(context, player)) {
                this.show(presentation, player, current);
            }
        }

        return true;
    }

    private void show(@NotNull TriggerPresentation presentation, @Nullable Player player, @NotNull WorldRegion area) {
        int width = this.region instanceof RectangleRegion rectangle ? rectangle.getRight() - rectangle.getLeft() : 0;
        int height = this.region instanceof RectangleRegion rectangle ? rectangle.getBottom() - rectangle.getTop() : 0;

        presentation.showEffect(player, this.effect, this.sound, area.getCenterX(), area.getCenterY(), width, height);
    }
}
