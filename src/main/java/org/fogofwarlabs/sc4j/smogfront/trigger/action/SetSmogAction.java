package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.map.WorldRegion;
import org.fogofwarlabs.sc4j.engine.trigger.RunningTrigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.smog.SmogSystem;
import org.jetbrains.annotations.NotNull;

/**
 * Sets the smog basin of a location ({@link SmogSystem#setBasinDensity}): the smog of its cells rises or falls towards the density, {@code 0}
 * for no basin up to {@value SmogSystem#FULL_DENSITY}, or has it at once ({@link SmogSystem#setDensity}).
 */
public final class SetSmogAction implements TriggerAction {
    private final @NotNull WorldRegion region;
    private final int density;
    private final boolean instant;

    /**
     * Creates a {@link SetSmogAction} instance.
     *
     * @param region  the location
     * @param density the density of the basin
     * @param instant {@code true} if the smog of the cells has the density at once, {@code false} if it rises or falls towards it
     */
    public SetSmogAction(@NotNull WorldRegion region, int density, boolean instant) {
        this.region  = region;
        this.density = density;
        this.instant = instant;
    }

    /**
     * @return the location
     */
    public @NotNull WorldRegion getRegion() {
        return this.region;
    }

    /**
     * @return the density of the basin
     */
    public int getDensity() {
        return this.density;
    }

    /**
     * @return {@code true} if the smog of the cells has the density at once, {@code false} if it rises or falls towards it
     */
    public boolean isInstant() {
        return this.instant;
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
        SmogSystem smog = context.getGame().getSystem(SmogSystem.KEY);
        WorldRegion current = context.resolveRegion(this.region);

        if (this.instant) {
            smog.setDensity(current, this.density);
        } else {
            smog.setBasinDensity(current, this.density);
        }

        return true;
    }
}
