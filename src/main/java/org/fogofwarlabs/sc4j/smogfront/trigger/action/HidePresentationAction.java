package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.trigger.RunningTrigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerPresentation;
import org.jetbrains.annotations.NotNull;

/**
 * Hides the leaderboard or the countdown of every player.
 */
public final class HidePresentationAction implements TriggerAction {
    /**
     * The action that hides the leaderboard.
     */
    public static final @NotNull HidePresentationAction LEADERBOARD = new HidePresentationAction(true);
    /**
     * The action that hides the countdown.
     */
    public static final @NotNull HidePresentationAction COUNTDOWN = new HidePresentationAction(false);

    private final boolean leaderboard;

    private HidePresentationAction(boolean leaderboard) {
        this.leaderboard = leaderboard;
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
        TriggerPresentation presentation = context.getGame().getSystem(TriggerPresentation.KEY);

        if (this.leaderboard) {
            presentation.setLeaderboard(null);
        } else {
            presentation.setCountdown(null);
        }

        return true;
    }
}
