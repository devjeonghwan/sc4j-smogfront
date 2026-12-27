package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.trigger.RunningTrigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.jetbrains.annotations.NotNull;

/**
 * Holds a note of the map's author about its trigger and does nothing.
 */
public final class CommentAction implements TriggerAction {
    private final @NotNull String text;

    /**
     * Creates a {@link CommentAction} instance.
     *
     * @param text the note
     */
    public CommentAction(@NotNull String text) {
        this.text = text;
    }

    /**
     * @return the note
     */
    public @NotNull String getText() {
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
        return true;
    }
}
