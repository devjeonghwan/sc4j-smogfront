package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.map.WorldRegion;
import org.fogofwarlabs.sc4j.engine.trigger.PlayerSelector;
import org.fogofwarlabs.sc4j.engine.trigger.RunningTrigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerPresentation;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Shows a text on a location as its label, or takes the label of the location away ({@link TriggerPresentation#setLabel}). The label stays until
 * another label of the location takes its place, follows a location that moves, and shows the current values of the variables it names.
 * {@link PlayerSelector#CURRENT}, {@link PlayerSelector#ALLIES} and {@link PlayerSelector#ENEMIES} are read for the player who looks at the
 * label.
 */
public final class ShowLabelAction implements TriggerAction {
    private final @NotNull PlayerSelector player;
    private final @NotNull WorldRegion region;
    private final @Nullable MapText text;

    /**
     * Creates a {@link ShowLabelAction} instance.
     *
     * @param player the players who see the label
     * @param region the location
     * @param text   the label, or {@code null} to take the label of the location away
     */
    public ShowLabelAction(@NotNull PlayerSelector player, @NotNull WorldRegion region, @Nullable MapText text) {
        this.player = player;
        this.region = region;
        this.text   = text;
    }

    /**
     * @return the players who see the label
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
     * @return the label, or {@code null} if the action takes the label of the location away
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
        context.getGame().getSystem(TriggerPresentation.KEY).setLabel(this);

        return true;
    }
}
