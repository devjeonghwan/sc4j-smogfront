package org.fogofwarlabs.sc4j.smogfront.trigger.condition;

import org.fogofwarlabs.sc4j.engine.trigger.Comparison;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerCondition;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerPresentation;
import org.fogofwarlabs.sc4j.smogfront.trigger.action.CountdownAction;
import org.jetbrains.annotations.NotNull;

/**
 * Compares the remaining time of the shown countdown in ticks with an amount; it does not hold while no countdown shows.
 */
public final class CountdownCondition implements TriggerCondition {
    private final @NotNull Comparison comparison;
    private final int amount;

    /**
     * Creates a {@link CountdownCondition} instance.
     *
     * @param comparison how the remaining time compares with the amount
     * @param amount     the amount in ticks
     */
    public CountdownCondition(@NotNull Comparison comparison, int amount) {
        this.comparison = comparison;
        this.amount     = amount;
    }

    /**
     * @return how the remaining time compares with the amount
     */
    public @NotNull Comparison getComparison() {
        return this.comparison;
    }

    /**
     * @return the amount in ticks
     */
    public int getAmount() {
        return this.amount;
    }


    /**
     * Tests the condition for the player whose triggers run.
     *
     * @param context the context of the evaluation
     * @return {@code true} if a countdown shows and its remaining time compares with the amount as asked, {@code false} otherwise
     */
    @Override
    public boolean test(@NotNull TriggerContext context) {
        CountdownAction countdown = context.getGame().getSystem(TriggerPresentation.KEY).getCountdown();

        return countdown != null && this.comparison.test(context.requireTimers().get(countdown.getTimer()), this.amount);
    }
}
