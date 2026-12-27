package org.fogofwarlabs.sc4j.smogfront.rules;

import org.fogofwarlabs.sc4j.engine.content.type.CapacityKind;
import org.fogofwarlabs.sc4j.engine.content.type.Faction;
import org.fogofwarlabs.sc4j.engine.economy.EconomySystem;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.game.GameInitializer;
import org.jetbrains.annotations.NotNull;

/**
 * Holds the supply of every player of a created game to the supply limit ({@link EconomySystem#setCapacityLimit}): the supply a player's units
 * provide counts up to the limit, and a unit is made only while its supply keeps the supply in use within the limit.
 * <p>
 * Determinism contract: the initializer reads only the game's content and draws no random value.
 */
public final class SupplyLimit implements GameInitializer {
    private final @NotNull CapacityKind supply;
    private final int limit;

    /**
     * Creates a {@link SupplyLimit} instance.
     *
     * @param supply the supply, the capacity kind of the limit
     * @param limit  the most supply the units of one player use
     */
    public SupplyLimit(@NotNull CapacityKind supply, int limit) {
        this.supply = supply;
        this.limit  = limit;
    }

    /**
     * Initializes a created game before its first tick.
     * <p>
     * Sets the supply limit of every player for every faction.
     *
     * @param game the game
     */
    @Override
    public void initialize(@NotNull Game game) {
        EconomySystem economy = game.getSystem(EconomySystem.KEY);

        for (Faction faction : game.getContent().getDefinition().getTypes(Faction.KIND).getTypes()) {
            for (int index = 0; index < game.getPlayerCount(); index++) {
                economy.setCapacityLimit(game.getPlayer(index), this.supply, faction, this.limit);
            }
        }
    }
}
