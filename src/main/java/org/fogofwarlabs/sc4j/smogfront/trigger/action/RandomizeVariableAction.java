package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.*;
import org.jetbrains.annotations.NotNull;

/**
 * Sets a variable to a random value of a range, drawn from the game's random generator: the value of the game, or a value of its own for every
 * selected player.
 */
public final class RandomizeVariableAction implements TriggerAction {
    private final @NotNull PlayerSelector player;
    private final @NotNull TriggerVariable variable;

    private final int minimum;
    private final int maximum;

    /**
     * Creates a {@link RandomizeVariableAction} instance.
     *
     * @param player   the players whose values change, not used for a variable of the game
     * @param variable the variable
     * @param minimum  the lowest value
     * @param maximum  the highest value
     */
    public RandomizeVariableAction(@NotNull PlayerSelector player, @NotNull TriggerVariable variable, int minimum, int maximum) {
        this.player   = player;
        this.variable = variable;

        this.minimum = minimum;
        this.maximum = maximum;
    }

    /**
     * @return the players whose values change, not used for a variable of the game
     */
    public @NotNull PlayerSelector getPlayer() {
        return this.player;
    }

    /**
     * @return the variable
     */
    public @NotNull TriggerVariable getVariable() {
        return this.variable;
    }

    /**
     * @return the lowest value
     */
    public int getMinimum() {
        return this.minimum;
    }

    /**
     * @return the highest value
     */
    public int getMaximum() {
        return this.maximum;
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
        Game game = context.getGame();
        TriggerVariables variables = game.getSystem(TriggerVariables.KEY);

        if (this.variable.getScope() == TriggerVariableScope.GAME) {
            variables.set(this.variable, this.draw(game));

            return true;
        }

        for (int index = 0; index < game.getPlayerCount(); index++) {
            Player selected = game.getPlayer(index);

            if (this.player.selects(context, selected)) {
                variables.set(selected, this.variable, this.draw(game));
            }
        }

        return true;
    }

    private int draw(@NotNull Game game) {
        return game.getRandom().nextRange(Math.min(this.minimum, this.maximum), Math.max(this.minimum, this.maximum));
    }
}
