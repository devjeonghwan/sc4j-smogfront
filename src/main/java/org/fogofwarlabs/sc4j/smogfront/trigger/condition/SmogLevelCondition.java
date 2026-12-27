package org.fogofwarlabs.sc4j.smogfront.trigger.condition;

import org.fogofwarlabs.sc4j.engine.map.WorldRegion;
import org.fogofwarlabs.sc4j.engine.trigger.Comparison;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerCondition;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.smog.SmogSystem;
import org.jetbrains.annotations.NotNull;

/**
 * Compares the smog density at the centre of a location with an amount, {@code 0} for clean air up to {@value SmogSystem#FULL_DENSITY};
 * {@value SmogSystem#SMOG_DENSITY} and more is smog.
 */
public final class SmogLevelCondition implements TriggerCondition {
    private final @NotNull WorldRegion region;

    private final @NotNull Comparison comparison;
    private final int amount;

    /**
     * Creates a {@link SmogLevelCondition} instance.
     *
     * @param region     the location
     * @param comparison how the density compares with the amount
     * @param amount     the amount
     */
    public SmogLevelCondition(@NotNull WorldRegion region, @NotNull Comparison comparison, int amount) {
        this.region = region;

        this.comparison = comparison;
        this.amount     = amount;
    }

    /**
     * @return the location
     */
    public @NotNull WorldRegion getRegion() {
        return this.region;
    }

    /**
     * @return how the density compares with the amount
     */
    public @NotNull Comparison getComparison() {
        return this.comparison;
    }

    /**
     * @return the amount
     */
    public int getAmount() {
        return this.amount;
    }


    /**
     * Tests the condition for the player whose triggers run.
     *
     * @param context the context of the evaluation
     * @return {@code true} if the density compares with the amount as asked, {@code false} otherwise
     */
    @Override
    public boolean test(@NotNull TriggerContext context) {
        WorldRegion current = context.resolveRegion(this.region);
        int density = context.getGame().getSystem(SmogSystem.KEY).findDensity(current.getCenterX(), current.getCenterY());

        return this.comparison.test(density, this.amount);
    }
}
