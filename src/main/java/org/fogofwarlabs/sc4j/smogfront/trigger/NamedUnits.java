package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.game.system.GameSystem;
import org.fogofwarlabs.sc4j.engine.game.system.SystemKey;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.NamedUnit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Places the named units of a custom map ({@link NamedUnit}) and finds the unit each name stands for while it lives.
 */
public interface NamedUnits extends GameSystem {
    /**
     * The key of the named units of a game.
     */
    @NotNull SystemKey<NamedUnits> KEY = SystemKey.of("smogfront.named-units", NamedUnits.class);

    /**
     * Places the named units of the game's map with their start health and invincibility. Called once while the map populates the game.
     *
     * @param game the game
     */
    void place(@NotNull Game game);

    /**
     * Finds the unit a name stands for.
     *
     * @param name the named unit of the map
     * @return the unit, or {@code null} if it was not placed or is no longer in the game
     */
    @Nullable Unit find(@NotNull NamedUnit name);
}
