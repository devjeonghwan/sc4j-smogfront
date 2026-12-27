package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.game.tick.GameClock;
import org.fogofwarlabs.sc4j.engine.trigger.RunningTrigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.jetbrains.annotations.NotNull;

/**
 * Pauses or resumes the game ({@link GameClock#setPaused}); it takes effect at the next tick. The triggers do not run while the game is
 * paused, so a person resumes a paused game.
 */
public final class PauseGameAction implements TriggerAction {
    /**
     * The action that pauses the game.
     */
    public static final @NotNull PauseGameAction PAUSE = new PauseGameAction(true);
    /**
     * The action that resumes the game.
     */
    public static final @NotNull PauseGameAction RESUME = new PauseGameAction(false);

    private final boolean paused;

    private PauseGameAction(boolean paused) {
        this.paused = paused;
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
        context.getGame().getClock().setPaused(this.paused);

        return true;
    }
}
