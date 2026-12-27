package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariable;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariableScope;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariables;
import org.fogofwarlabs.sc4j.engine.trigger.ValueOperation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Reads and changes the values of variables whose scope the caller does not know ({@link TriggerVariables}).
 */
public final class TriggerVariableUtils {
    /**
     * Returns the value of a variable: the value of the game, or the value of a player for a variable held for each player.
     *
     * @param game     the game
     * @param variable the variable of the game's map
     * @param player   the player, or {@code null} for none
     * @return the value, {@code 0} for a variable held for each player without a player
     */
    public static int get(@NotNull Game game, @NotNull TriggerVariable variable, @Nullable Player player) {
        TriggerVariables variables = game.getSystem(TriggerVariables.KEY);

        if (variable.getScope() == TriggerVariableScope.GAME) {
            return variables.get(variable);
        }

        return player != null ? variables.get(player, variable) : 0;
    }

    /**
     * Adds to the value of a variable: to the value of the game, or to the value of a player for a variable held for each player.
     *
     * @param game     the game
     * @param variable the variable of the game's map
     * @param player   the player
     * @param amount   the added amount
     */
    public static void add(@NotNull Game game, @NotNull TriggerVariable variable, @NotNull Player player, int amount) {
        TriggerVariables variables = game.getSystem(TriggerVariables.KEY);
        int value = ValueOperation.ADD.apply(get(game, variable, player), amount);

        if (variable.getScope() == TriggerVariableScope.GAME) {
            variables.set(variable, value);
        } else {
            variables.set(player, variable, value);
        }
    }

    private TriggerVariableUtils() {
    }
}
