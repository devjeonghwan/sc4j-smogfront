package org.fogofwarlabs.sc4j.smogfront.trigger.condition;

import org.fogofwarlabs.sc4j.engine.trigger.Comparison;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerCondition;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.computer.ComputerLevel;
import org.fogofwarlabs.sc4j.smogfront.computer.GameDifficultyUtils;
import org.jetbrains.annotations.NotNull;

/**
 * Compares the difficulty of the game ({@link GameDifficultyUtils}) with a level; the levels are ordered from easy to hard.
 */
public final class DifficultyCondition implements TriggerCondition {
    private final @NotNull Comparison comparison;
    private final @NotNull ComputerLevel level;

    /**
     * Creates a {@link DifficultyCondition} instance.
     *
     * @param comparison how the difficulty compares with the level
     * @param level      the level
     */
    public DifficultyCondition(@NotNull Comparison comparison, @NotNull ComputerLevel level) {
        this.comparison = comparison;
        this.level      = level;
    }

    /**
     * @return how the difficulty compares with the level
     */
    public @NotNull Comparison getComparison() {
        return this.comparison;
    }

    /**
     * @return the level
     */
    public @NotNull ComputerLevel getLevel() {
        return this.level;
    }


    /**
     * Tests the condition for the player whose triggers run.
     *
     * @param context the context of the evaluation
     * @return {@code true} if the difficulty compares with the level as asked, {@code false} otherwise
     */
    @Override
    public boolean test(@NotNull TriggerContext context) {
        return this.comparison.test(GameDifficultyUtils.get(context.getGame().getSetup().getOptions()).ordinal(), this.level.ordinal());
    }
}
