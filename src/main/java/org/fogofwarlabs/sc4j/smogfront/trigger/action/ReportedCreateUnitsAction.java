package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.base.log.Logger;
import org.fogofwarlabs.sc4j.engine.collision.CollisionSystem;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.lifecycle.UnitLifecycle;
import org.fogofwarlabs.sc4j.engine.lifecycle.UnitPlacement;
import org.fogofwarlabs.sc4j.engine.map.RectangleRegion;
import org.fogofwarlabs.sc4j.engine.map.WorldRegion;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.RunningTrigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.engine.trigger.action.CreateUnitsAction;
import org.jetbrains.annotations.NotNull;

/**
 * Creates units as the engine's {@link CreateUnitsAction} does, each at the free position nearest to the current center of its region, and
 * writes a log line the first time units find no free position, so that a map whose units do not fit where its triggers create them shows.
 */
public final class ReportedCreateUnitsAction implements TriggerAction {
    private static final @NotNull Logger LOGGER = Logger.of(ReportedCreateUnitsAction.class);

    private static @NotNull String describe(@NotNull WorldRegion region) {
        return region instanceof RectangleRegion named ? named.getName() : region.getCenterX() + "," + region.getCenterY();
    }


    private final @NotNull CreateUnitsAction action;

    private boolean reported;

    /**
     * Creates a {@link ReportedCreateUnitsAction} instance.
     *
     * @param action the engine's action, which names the owner, the unit type, the region and the number of units
     */
    public ReportedCreateUnitsAction(@NotNull CreateUnitsAction action) {
        this.action = action;

        this.reported = false;
    }

    /**
     * @return the engine's action
     */
    public @NotNull CreateUnitsAction getAction() {
        return this.action;
    }


    /**
     * Runs the action for the player whose triggers run.
     *
     * @param context the context of the evaluation
     * @param trigger the running trigger
     * @return {@code true}: the action finishes
     */
    @Override
    public boolean execute(@NotNull TriggerContext context, @NotNull RunningTrigger trigger) {
        Game game = context.getGame();
        WorldRegion area = context.resolveRegion(this.action.getRegion());
        int dropped = 0;

        for (int index = 0; index < game.getPlayerCount(); index++) {
            Player owner = game.getPlayer(index);

            if (this.action.getPlayer().selects(context, owner)) {
                dropped += this.createUnits(game, owner, area);
            }
        }

        if (dropped > 0 && !this.reported) {
            this.reported = true;

            LOGGER.warning("UNITS NOT CREATED: {0} units find no free place, each player gets {1} {2} at {3}",
                           dropped, this.action.getCount(), this.action.getUnitType().getId(), describe(this.action.getRegion()));
        }

        return true;
    }

    /**
     * Creates the units of one player.
     *
     * @return the number of units without a free position
     */
    private int createUnits(@NotNull Game game, @NotNull Player owner, @NotNull WorldRegion area) {
        UnitLifecycle lifecycle = game.getUnitLifecycle();
        UnitPlacement placement = game.getSystem(CollisionSystem.KEY);
        int dropped = 0;

        for (int created = 0; created < this.action.getCount(); created++) {
            Unit unit = lifecycle.spawn(owner, this.action.getUnitType(), area.getCenterX(), area.getCenterY(), placement);

            if (unit != null) {
                lifecycle.complete(unit);
            } else {
                dropped++;
            }
        }

        return dropped;
    }
}
