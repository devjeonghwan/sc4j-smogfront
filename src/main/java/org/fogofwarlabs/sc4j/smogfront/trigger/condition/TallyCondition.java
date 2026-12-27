package org.fogofwarlabs.sc4j.smogfront.trigger.condition;

import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.Comparison;
import org.fogofwarlabs.sc4j.engine.trigger.PlayerSelector;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerCondition;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerEventCounters;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Compares the kills or the deaths of the selected players together with an amount ({@link TriggerEventCounters}).
 */
public final class TallyCondition implements TriggerCondition {
    private final boolean kills;
    private final @NotNull PlayerSelector player;
    private final @Nullable UnitType unitType;

    private final @NotNull Comparison comparison;
    private final int amount;

    /**
     * Creates a {@link TallyCondition} instance.
     *
     * @param kills      {@code true} to compare the kills, {@code false} to compare the deaths
     * @param player     the players
     * @param unitType   the type of the counted units, or {@code null} for every type
     * @param comparison how the tally compares with the amount
     * @param amount     the amount
     */
    public TallyCondition(boolean kills, @NotNull PlayerSelector player, @Nullable UnitType unitType, @NotNull Comparison comparison, int amount) {
        this.kills    = kills;
        this.player   = player;
        this.unitType = unitType;

        this.comparison = comparison;
        this.amount     = amount;
    }

    /**
     * @return {@code true} if the condition compares the kills, {@code false} if it compares the deaths
     */
    public boolean isKills() {
        return this.kills;
    }

    /**
     * @return the players
     */
    public @NotNull PlayerSelector getPlayer() {
        return this.player;
    }

    /**
     * @return the type of the counted units, or {@code null} for every type
     */
    public @Nullable UnitType getUnitType() {
        return this.unitType;
    }

    /**
     * @return how the tally compares with the amount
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
     * @return {@code true} if the tally compares with the amount as asked, {@code false} otherwise or without a player
     */
    @Override
    public boolean test(@NotNull TriggerContext context) {
        Game game = context.getGame();
        TriggerEventCounters counters = game.getSystem(TriggerEventCounters.KEY);
        boolean found = false;
        int tally = 0;

        for (int index = 0; index < game.getPlayerCount(); index++) {
            Player selected = game.getPlayer(index);

            if (this.player.selects(context, selected)) {
                found = true;
                tally += this.kills ? counters.getKills(selected, this.unitType) : counters.getDeaths(selected, this.unitType);
            }
        }

        return found && this.comparison.test(tally, this.amount);
    }
}
