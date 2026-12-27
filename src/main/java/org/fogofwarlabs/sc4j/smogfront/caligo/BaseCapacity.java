package org.fogofwarlabs.sc4j.smogfront.caligo;

import org.fogofwarlabs.sc4j.engine.content.table.TypeTable;
import org.fogofwarlabs.sc4j.engine.content.type.CapacityKind;
import org.fogofwarlabs.sc4j.engine.content.type.Faction;
import org.fogofwarlabs.sc4j.engine.economy.EconomySystem;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.game.GameInitializer;
import org.jetbrains.annotations.NotNull;

/**
 * Gives every player of a created game the base capacity of each faction ({@link CaligoProperties#BASE_CAPACITY}), which no unit provides
 * and no loss takes away.
 * <p>
 * Determinism contract: the initializer reads only the game's content and draws no random value.
 */
public final class BaseCapacity implements GameInitializer {
    /**
     * Creates a {@link BaseCapacity} instance.
     */
    public BaseCapacity() {
    }

    /**
     * Initializes a created game before its first tick.
     * <p>
     * Adds the base capacity of every faction to the provided capacity of that faction of every player.
     *
     * @param game the game
     */
    @Override
    public void initialize(@NotNull Game game) {
        EconomySystem economy = game.getSystem(EconomySystem.KEY);
        TypeTable<Faction> factions = game.getContent().getTable(Faction.KIND);

        for (Faction faction : game.getContent().getDefinition().getTypes(Faction.KIND).getTypes()) {
            for (CapacityKind kind : game.getContent().getDefinition().getTypes(CapacityKind.KIND).getTypes()) {
                int amount = factions.get(CaligoProperties.BASE_CAPACITY, faction, kind);

                for (int index = 0; amount > 0 && index < game.getPlayerCount(); index++) {
                    economy.addCapacityProvided(game.getPlayer(index), kind, faction, amount);
                }
            }
        }
    }
}
