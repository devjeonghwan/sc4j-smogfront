package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.game.system.GameSystem;
import org.fogofwarlabs.sc4j.engine.game.system.SystemKey;
import org.jetbrains.annotations.NotNull;

/**
 * Keeps the units that take no damage: a hit on such a unit leaves its hit points as they were.
 */
public interface UnitInvincibility extends GameSystem {
    /**
     * The key of the invincibility of a game.
     */
    @NotNull SystemKey<UnitInvincibility> KEY = SystemKey.of("smogfront.invincibility", UnitInvincibility.class);

    /**
     * Tests whether a unit takes no damage.
     *
     * @param unit the unit
     * @return {@code true} if hits leave the unit's hit points as they were, {@code false} otherwise
     */
    boolean isInvincible(@NotNull Unit unit);

    /**
     * Makes a unit take no damage or take damage again.
     *
     * @param unit       the unit
     * @param invincible whether hits leave the unit's hit points as they were
     */
    void setInvincible(@NotNull Unit unit, boolean invincible);
}
