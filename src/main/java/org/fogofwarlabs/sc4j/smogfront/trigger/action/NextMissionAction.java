package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.trigger.RunningTrigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerPresentation;
import org.jetbrains.annotations.NotNull;

/**
 * Chooses the mission a campaign goes on with after the game ({@link TriggerPresentation#setNextMission}).
 */
public final class NextMissionAction implements TriggerAction {
    private final @NotNull String mission;

    /**
     * Creates a {@link NextMissionAction} instance.
     *
     * @param mission the name of the next mission in its campaign
     */
    public NextMissionAction(@NotNull String mission) {
        this.mission = mission;
    }

    /**
     * @return the name of the next mission in its campaign
     */
    public @NotNull String getMission() {
        return this.mission;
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
        context.getGame().getSystem(TriggerPresentation.KEY).setNextMission(this);

        return true;
    }
}
