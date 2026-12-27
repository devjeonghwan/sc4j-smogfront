package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.content.type.SoundType;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.engine.trigger.*;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerPresentation;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Shows a transmission to every player of a group: the picture of a unit type with a text and a sound for a time
 * ({@link TriggerPresentation#transmit}). A transmission that waits holds its trigger until the time passed, as a wait does.
 */
public final class TransmissionAction implements TriggerAction {
    private final @NotNull PlayerSelector player;
    private final @Nullable UnitType portrait;
    private final @Nullable ResourceKey picture;
    private final @Nullable MapText speaker;
    private final @NotNull MapText text;
    private final @Nullable SoundType sound;

    private final int duration;
    private final boolean waiting;

    /**
     * Creates a {@link TransmissionAction} instance.
     *
     * @param player   the players who see the transmission
     * @param portrait the unit type whose picture is shown, or {@code null} for none
     * @param picture  the picture of the pack that is shown instead of a unit type, or {@code null} for none
     * @param speaker  the name of who speaks, or {@code null} for none
     * @param text     the text
     * @param sound    the sound, or {@code null} for none
     * @param duration the time the transmission shows, in ticks
     * @param waiting  whether the trigger waits until the time passed
     */
    public TransmissionAction(@NotNull PlayerSelector player,
                              @Nullable UnitType portrait, @Nullable ResourceKey picture, @Nullable MapText speaker,
                              @NotNull MapText text, @Nullable SoundType sound,
                              int duration, boolean waiting) {
        this.player   = player;
        this.portrait = portrait;
        this.picture  = picture;
        this.speaker  = speaker;
        this.text     = text;
        this.sound    = sound;

        this.duration = duration;
        this.waiting  = waiting;
    }

    /**
     * @return the players who see the transmission
     */
    public @NotNull PlayerSelector getPlayer() {
        return this.player;
    }

    /**
     * @return the unit type whose picture is shown, or {@code null} for none
     */
    public @Nullable UnitType getPortrait() {
        return this.portrait;
    }

    /**
     * @return the picture of the pack that is shown instead of a unit type, or {@code null} for none
     */
    public @Nullable ResourceKey getPicture() {
        return this.picture;
    }

    /**
     * @return the name of who speaks, or {@code null} for none
     */
    public @Nullable MapText getSpeaker() {
        return this.speaker;
    }

    /**
     * @return the text
     */
    public @NotNull MapText getText() {
        return this.text;
    }

    /**
     * @return the sound, or {@code null} for none
     */
    public @Nullable SoundType getSound() {
        return this.sound;
    }

    /**
     * @return the time the transmission shows, in ticks
     */
    public int getDuration() {
        return this.duration;
    }

    /**
     * @return {@code true} if the trigger waits until the time passed, {@code false} otherwise
     */
    public boolean isWaiting() {
        return this.waiting;
    }


    /**
     * Runs the action for the player whose triggers run.
     * <p>
     * Shows the transmission once; a waiting transmission then finishes in the first run after its wait is over.
     *
     * @param context the context of the evaluation
     * @param trigger the running trigger
     * @return {@code true} once the action finished, {@code false} while the trigger waits
     */
    @Override
    public boolean execute(@NotNull TriggerContext context, @NotNull RunningTrigger trigger) {
        TriggerWait wait = trigger.getWait();

        if (trigger.isWaiting()) {
            if (wait.isRunning()) {
                return false;
            }

            trigger.setWaiting(false);

            return true;
        }

        if (this.waiting && !trigger.canStartWait()) {
            return false;
        }

        this.show(context);

        if (!this.waiting || this.duration <= 0) {
            return true;
        }

        wait.start(this.duration);
        trigger.setWaiting(true);

        return false;
    }

    private void show(@NotNull TriggerContext context) {
        Game game = context.getGame();
        TriggerPresentation presentation = game.getSystem(TriggerPresentation.KEY);

        for (int index = 0; index < game.getPlayerCount(); index++) {
            Player player = game.getPlayer(index);

            if (this.player.selects(context, player)) {
                presentation.transmit(player, this);
            }
        }
    }
}
