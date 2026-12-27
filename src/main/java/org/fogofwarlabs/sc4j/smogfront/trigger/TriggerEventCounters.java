package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.game.system.GameSystem;
import org.fogofwarlabs.sc4j.engine.game.system.SystemKey;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.EventCounter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Counts the events of a custom map's game that triggers ask for: the kills and deaths of each player by unit type, and the event counters of
 * the map ({@link EventCounter}), which add to the map's variables as the events happen.
 */
public interface TriggerEventCounters extends GameSystem {
    /**
     * The key of the event counters of a game.
     */
    @NotNull SystemKey<TriggerEventCounters> KEY = SystemKey.of("smogfront.trigger-counters", TriggerEventCounters.class);

    /**
     * Returns the number of units a player is credited with killing.
     *
     * @param player   the player
     * @param unitType the type of the killed units, or {@code null} for every type
     * @return the number of kills
     */
    int getKills(@NotNull Player player, @Nullable UnitType unitType);

    /**
     * Returns the number of units of a player that died.
     *
     * @param player   the player
     * @param unitType the type of the units, or {@code null} for every type
     * @return the number of deaths
     */
    int getDeaths(@NotNull Player player, @Nullable UnitType unitType);
}
