package org.fogofwarlabs.sc4j.smogfront.ability;

import org.fogofwarlabs.sc4j.engine.content.registry.ContentRegistry;
import org.fogofwarlabs.sc4j.engine.content.type.ContentId;
import org.fogofwarlabs.sc4j.engine.content.type.StatusType;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.event.EventBus;
import org.fogofwarlabs.sc4j.engine.game.system.SystemContext;
import org.fogofwarlabs.sc4j.engine.movement.MovementSystem;
import org.fogofwarlabs.sc4j.engine.status.StandardStatusSystem;
import org.fogofwarlabs.sc4j.engine.status.StatusAppliedEvent;
import org.fogofwarlabs.sc4j.engine.status.StatusEndedEvent;
import org.jetbrains.annotations.NotNull;

/**
 * The statuses the abilities, the gas clouds and the tethers put on units for a time:
 * <ul>
 *     <li>{@link #SLOW}: the top speed and the acceleration of the unit are lowered by the strength in percent ({@link StatusSpeedModifier});</li>
 *     <li>{@link #HASTE}: the top speed and the acceleration of the unit are raised by the strength in percent, and its weapons fire that much
 *     faster ({@link StatusCooldownModifier});</li>
 *     <li>{@link #CONTROL}: the unit belongs to another player and goes back to its owner when the time is over ({@link ControlStatus});</li>
 *     <li>{@link #DAMAGE}: the unit loses the strength in hit points once per second ({@link DamageStatus}).</li>
 * </ul>
 * <p>
 * A new apply keeps the larger strength and the longer time of the old and the new one ({@link StandardStatusSystem}).
 */
public final class SmogfrontStatuses {
    private static final @NotNull String NAMESPACE = "smogfront";

    /**
     * The status of a slowed unit; its strength is the lost speed in percent.
     */
    public static final @NotNull StatusType SLOW = new StatusType(ContentId.of(NAMESPACE, "slow"));
    /**
     * The status of a hastened unit; its strength is the gained speed in percent.
     */
    public static final @NotNull StatusType HASTE = new StatusType(ContentId.of(NAMESPACE, "haste"));
    /**
     * The status of a unit another player controls; its strength is the index of the player the unit goes back to.
     */
    public static final @NotNull StatusType CONTROL = new StatusType(ContentId.of(NAMESPACE, "control"));
    /**
     * The status of a unit that is hurt over time; its strength is the hit points lost per second.
     */
    public static final @NotNull StatusType DAMAGE = new StatusType(ContentId.of(NAMESPACE, "damage"));

    /**
     * Registers the statuses in a content registry.
     *
     * @param registry the open content registry of a game definition
     * @throws IllegalArgumentException if the registry already has a status
     * @throws IllegalStateException    if the registration is closed
     */
    public static void register(@NotNull ContentRegistry registry) {
        registry.register(SLOW);
        registry.register(HASTE);
        registry.register(CONTROL);
        registry.register(DAMAGE);
    }

    /**
     * Creates a {@link StandardStatusSystem} instance with the behaviors of the statuses. The slow and the haste need none: the modifiers read
     * them.
     *
     * @return the created {@link StandardStatusSystem} instance
     */
    public static @NotNull StandardStatusSystem createSystem() {
        return new StandardStatusSystem.Builder().setBehavior(CONTROL, new ControlStatus())
                                                 .setBehavior(DAMAGE, new DamageStatus())
                                                 .build();
    }

    /**
     * Adds the listeners that recalculate the speed of a unit when a slow or a haste is applied or ends.
     *
     * @param context the setup, the map and the attached systems of the game
     * @param events  the event bus of the game, open for registration
     */
    public static void addListeners(@NotNull SystemContext context, @NotNull EventBus events) {
        MovementSystem movement = context.require(MovementSystem.KEY);

        events.addListener(StatusAppliedEvent.TYPE, event -> recalculateSpeed(movement, event.getUnit(), event.getStatus()));
        events.addListener(StatusEndedEvent.TYPE, event -> recalculateSpeed(movement, event.getUnit(), event.getStatus()));
    }

    private static void recalculateSpeed(@NotNull MovementSystem movement, @NotNull Unit unit, @NotNull StatusType status) {
        if (status == SLOW || status == HASTE) {
            movement.recalculateSpeed(unit);
        }
    }

    private SmogfrontStatuses() {
    }
}
