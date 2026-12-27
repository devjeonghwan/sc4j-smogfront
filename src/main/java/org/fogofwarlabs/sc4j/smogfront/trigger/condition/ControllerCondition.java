package org.fogofwarlabs.sc4j.smogfront.trigger.condition;

import org.fogofwarlabs.sc4j.engine.game.ControllerKind;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.game.PlayerSlot;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.PlayerSelector;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerCondition;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.jetbrains.annotations.NotNull;

/**
 * Tests whether the game has a player of a group that a person, or that a computer plays.
 */
public final class ControllerCondition implements TriggerCondition {
    private final @NotNull PlayerSelector player;
    private final boolean computer;

    /**
     * Creates a {@link ControllerCondition} instance.
     *
     * @param player   the players one of which must be played that way
     * @param computer {@code true} to test for a computer, {@code false} to test for a person
     */
    public ControllerCondition(@NotNull PlayerSelector player, boolean computer) {
        this.player   = player;
        this.computer = computer;
    }

    /**
     * @return the players one of which must be played that way
     */
    public @NotNull PlayerSelector getPlayer() {
        return this.player;
    }

    /**
     * @return {@code true} if the condition tests for a computer, {@code false} if it tests for a person
     */
    public boolean isComputer() {
        return this.computer;
    }


    /**
     * Tests the condition for the player whose triggers run.
     *
     * @param context the context of the evaluation
     * @return {@code true} if a player of the group is played that way, {@code false} otherwise
     */
    @Override
    public boolean test(@NotNull TriggerContext context) {
        Game game = context.getGame();
        ControllerKind kind = this.computer ? ControllerKind.COMPUTER : ControllerKind.HUMAN;

        for (int index = 0; index < game.getPlayerCount(); index++) {
            Player player = game.getPlayer(index);
            PlayerSlot slot = game.findSlot(player);

            if (slot != null && slot.getControllerKind() == kind && this.player.selects(context, player)) {
                return true;
            }
        }

        return false;
    }
}
