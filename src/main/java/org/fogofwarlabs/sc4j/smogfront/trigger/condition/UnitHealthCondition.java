package org.fogofwarlabs.sc4j.smogfront.trigger.condition;

import org.fogofwarlabs.sc4j.engine.combat.CombatSystem;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.trigger.Comparison;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerCondition;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.trigger.NamedUnits;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.NamedUnit;
import org.jetbrains.annotations.NotNull;

/**
 * Compares the health of a named unit of the map in percent of its maximum hit points with an amount; a unit that no longer lives has
 * {@code 0}.
 */
public final class UnitHealthCondition implements TriggerCondition {
    private final @NotNull NamedUnit unit;

    private final @NotNull Comparison comparison;
    private final int amount;

    /**
     * Creates a {@link UnitHealthCondition} instance.
     *
     * @param unit       the named unit
     * @param comparison how the health compares with the amount
     * @param amount     the amount in percent
     */
    public UnitHealthCondition(@NotNull NamedUnit unit, @NotNull Comparison comparison, int amount) {
        this.unit = unit;

        this.comparison = comparison;
        this.amount     = amount;
    }

    /**
     * @return the named unit
     */
    public @NotNull NamedUnit getUnit() {
        return this.unit;
    }

    /**
     * @return how the health compares with the amount
     */
    public @NotNull Comparison getComparison() {
        return this.comparison;
    }

    /**
     * @return the amount in percent
     */
    public int getAmount() {
        return this.amount;
    }


    /**
     * Tests the condition for the player whose triggers run.
     *
     * @param context the context of the evaluation
     * @return {@code true} if the health compares with the amount as asked, {@code false} otherwise
     */
    @Override
    public boolean test(@NotNull TriggerContext context) {
        Unit found = context.getGame().getSystem(NamedUnits.KEY).find(this.unit);

        if (found == null) {
            return this.comparison.test(0, this.amount);
        }

        CombatSystem combat = context.getGame().getSystem(CombatSystem.KEY);
        int maximum = combat.getMaximumHitPoints(found);
        int health = maximum > 0 ? (int) ((long) combat.getHitPoints(found) * NamedUnit.FULL_HEALTH / maximum) : 0;

        return this.comparison.test(health, this.amount);
    }
}
