package org.fogofwarlabs.sc4j.smogfront.ability;

import org.fogofwarlabs.sc4j.engine.combat.CombatSystem;
import org.fogofwarlabs.sc4j.engine.content.type.StatusType;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.math.FixedPointUtils;
import org.fogofwarlabs.sc4j.engine.status.StatusBehavior;
import org.fogofwarlabs.sc4j.engine.status.StatusSystem;
import org.jetbrains.annotations.NotNull;

/**
 * Lets a unit lose the strength of its status in hit points once per second ({@link SmogfrontStatuses#DAMAGE}), the last time in the tick the
 * status ends.
 */
public final class DamageStatus implements StatusBehavior {
    /**
     * The ticks between two hits.
     */
    public static final int INTERVAL = 20;

    /**
     * Creates a {@link DamageStatus} instance.
     */
    public DamageStatus() {
    }

    /**
     * Runs a status of a unit for one tick.
     * <p>
     * Hits the unit every {@value #INTERVAL} ticks.
     *
     * @param game   the game
     * @param unit   the unit that holds the status
     * @param status the status kind
     */
    @Override
    public void update(@NotNull Game game, @NotNull Unit unit, @NotNull StatusType status) {
        StatusSystem statuses = game.getSystem(StatusSystem.KEY);

        if ((statuses.getRemainingTime(unit, status) - 1) % INTERVAL == 0) {
            game.getSystem(CombatSystem.KEY).dealDamage(unit, statuses.getStrength(unit, status) * FixedPointUtils.ONE, null);
        }
    }
}
