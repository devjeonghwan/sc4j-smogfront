package org.fogofwarlabs.sc4j.smogfront.trigger.condition;

import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.*;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerVariableUtils;
import org.jetbrains.annotations.NotNull;

/**
 * Tests whether a variable of the map is set (not {@code 0}) or cleared ({@code 0}).
 */
public final class SwitchCondition implements TriggerCondition {
    private final @NotNull TriggerVariable variable;
    private final @NotNull PlayerSelector player;
    private final boolean set;

    /**
     * Creates a {@link SwitchCondition} instance.
     *
     * @param variable the variable
     * @param player   the player whose value counts for a variable held for each player, the first one of several
     * @param set      {@code true} to test for set, {@code false} to test for cleared
     */
    public SwitchCondition(@NotNull TriggerVariable variable, @NotNull PlayerSelector player, boolean set) {
        this.variable = variable;
        this.player   = player;
        this.set      = set;
    }

    /**
     * @return the variable
     */
    public @NotNull TriggerVariable getVariable() {
        return this.variable;
    }

    /**
     * @return the player whose value counts for a variable held for each player
     */
    public @NotNull PlayerSelector getPlayer() {
        return this.player;
    }

    /**
     * @return {@code true} if the condition tests for set, {@code false} if it tests for cleared
     */
    public boolean isSet() {
        return this.set;
    }


    /**
     * Tests the condition for the player whose triggers run.
     *
     * @param context the context of the evaluation
     * @return {@code true} if the variable is set or cleared as asked, {@code false} otherwise or without the player
     */
    @Override
    public boolean test(@NotNull TriggerContext context) {
        boolean game = this.variable.getScope() == TriggerVariableScope.GAME;
        Player selected = game ? null : this.player.findFirst(context);

        return (game || selected != null) && (TriggerVariableUtils.get(context.getGame(), this.variable, selected) != 0) == this.set;
    }
}
