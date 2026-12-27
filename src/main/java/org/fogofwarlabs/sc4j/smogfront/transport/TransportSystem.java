package org.fogofwarlabs.sc4j.smogfront.transport;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.action.ActionVerdict;
import org.fogofwarlabs.sc4j.engine.cargo.StandardCargoSystem;
import org.fogofwarlabs.sc4j.engine.cargo.UnitLoadingEvent;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.lifecycle.RemovalCause;
import org.fogofwarlabs.sc4j.engine.lifecycle.UnitRemovedEvent;
import org.fogofwarlabs.sc4j.engine.production.TransformationSystem;
import org.fogofwarlabs.sc4j.engine.status.StatusSystem;
import org.fogofwarlabs.sc4j.smogfront.ability.SmogfrontStatuses;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The engine default cargo system ({@link StandardCargoSystem}) with the game's rules:
 * <ul>
 *     <li>a controlled unit ({@link SmogfrontStatuses#CONTROL}) neither boards nor takes units in, and a unit in the middle of a mode switch
 *     ({@link TransformationSystem}) does not board;</li>
 *     <li>the units in a transport that leaves the game are lost with it ({@link #LOST}): they leave neither bodies nor wrecks.</li>
 * </ul>
 */
public final class TransportSystem extends StandardCargoSystem {
    /**
     * The most units a transport carries.
     */
    public static final int MAXIMUM_CARGO = 8;
    /**
     * The largest gap in world units between a transport and a unit or wreck it takes up, and the largest distance between a transport and the
     * point it sets its cargo down at.
     */
    public static final int REACH = 24;

    /**
     * The removal cause of a unit in a transport that leaves the game.
     */
    public static final @NotNull RemovalCause LOST = new RemovalCause("lost-on-board", false);

    private static <T> @NotNull T requireAttached(@Nullable T value) {
        if (value == null) {
            throw Exceptions.newIllegalStateException("The transport system is not attached.");
        }

        return value;
    }


    private @Nullable Game game;

    /**
     * Creates a {@link TransportSystem} instance. It keeps no cargo until it is attached.
     */
    public TransportSystem() {
        super(new Builder().setSlotCount(MAXIMUM_CARGO));

        this.game = null;
    }

    /**
     * Resolves what this system uses from the game. Called once, after every system exists.
     *
     * @param game the game
     */
    @Override
    public void attach(@NotNull Game game) {
        super.attach(game);

        this.game = game;
    }

    /**
     * Checks whether a unit may board a container now, without loading it. A check the system's rules allow asks the listeners of
     * {@link UnitLoadingEvent}.
     * <p>
     * Then a controlled unit or container is refused with {@link ActionVerdict#INVALID_TARGET}, and a unit that switches its mode with
     * {@link ActionVerdict#BUSY}.
     *
     * @param unit      the unit that would board
     * @param container the container
     * @return {@link ActionVerdict#ALLOWED} if the unit may board, else why not
     * @throws IllegalStateException if the system is not attached
     */
    @Override
    public @NotNull ActionVerdict checkLoad(@NotNull Unit unit, @NotNull Unit container) {
        Game attachedGame = requireAttached(this.game);
        ActionVerdict verdict = super.checkLoad(unit, container);

        if (!verdict.isAllowed()) {
            return verdict;
        }

        StatusSystem statuses = attachedGame.getSystem(StatusSystem.KEY);

        if (statuses.isActive(unit, SmogfrontStatuses.CONTROL) || statuses.isActive(container, SmogfrontStatuses.CONTROL)) {
            return ActionVerdict.INVALID_TARGET;
        }

        return attachedGame.getSystem(TransformationSystem.KEY).isTransforming(unit) ? ActionVerdict.BUSY : ActionVerdict.ALLOWED;
    }

    /**
     * Frees the slot of a passenger that left the game inside its container.
     * <p>
     * Takes the passengers of a container that left the game out of the game ({@link #LOST}).
     *
     * @param event the event of the removed unit
     * @throws IllegalStateException if the system is not attached
     */
    @Override
    protected void onUnitRemoved(@NotNull UnitRemovedEvent event) {
        super.onUnitRemoved(event);

        if (this.getPassengerCount(event.getUnit()) == 0) {
            return;
        }

        for (Unit passenger : this.getPassengers(event.getUnit())) {
            requireAttached(this.game).getUnitLifecycle().remove(passenger, LOST);
        }
    }
}
