package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.trigger.RunningTrigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerPresentation;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Shows the remaining time of a trigger timer as the countdown of every player, with a label ({@link TriggerPresentation#setCountdown}).
 */
public final class CountdownAction implements TriggerAction {
    private final int timer;
    private final @Nullable MapText label;

    /**
     * Creates a {@link CountdownAction} instance.
     *
     * @param timer the timer index
     * @param label the label beside the time, or {@code null} for none
     */
    public CountdownAction(int timer, @Nullable MapText label) {
        this.timer = timer;
        this.label = label;
    }

    /**
     * @return the timer index
     */
    public int getTimer() {
        return this.timer;
    }

    /**
     * @return the label beside the time, or {@code null} for none
     */
    public @Nullable MapText getLabel() {
        return this.label;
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
        context.getGame().getSystem(TriggerPresentation.KEY).setCountdown(this);

        return true;
    }
}
