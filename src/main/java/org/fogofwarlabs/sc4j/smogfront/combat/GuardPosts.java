package org.fogofwarlabs.sc4j.smogfront.combat;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.column.BooleanColumn;
import org.fogofwarlabs.sc4j.engine.column.ColumnKey;
import org.fogofwarlabs.sc4j.engine.column.ColumnReset;
import org.fogofwarlabs.sc4j.engine.column.IntColumn;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.entity.pool.EntityPool;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.game.system.ColumnRegistrar;
import org.fogofwarlabs.sc4j.engine.game.system.GameSystem;
import org.fogofwarlabs.sc4j.engine.game.system.SystemKey;
import org.fogofwarlabs.sc4j.engine.lifecycle.UnitExitedContainerEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps the guard post of each unit that guards ({@link SentryBehavior}) in columns of the unit pool: the position the unit guards, whether
 * it is away from it after a target or on its way back, and whether it already stepped out of the range of an attacker it could not reach. A
 * unit that is set down from a container takes the place where it was set down as its post.
 * <p>
 * Determinism contract: the system draws no random value and allocates nothing after it is attached.
 */
public final class GuardPosts implements GameSystem {
    /**
     * The key of the guard posts of a game.
     */
    public static final @NotNull SystemKey<GuardPosts> KEY = SystemKey.of("smogfront.guard-posts", GuardPosts.class);

    /**
     * The state of a unit that stands at its post.
     */
    public static final int STANDING = 0;
    /**
     * The state of a unit that left its post after a target.
     */
    public static final int CHASING = 1;
    /**
     * The state of a unit on its way to its post.
     */
    public static final int RETURNING = 2;

    private static final @NotNull ColumnKey<IntColumn> POST_X = ColumnKey.ofInt("smogfront.guard.post-x", 0, ColumnReset.ON_ALLOCATE);
    private static final @NotNull ColumnKey<IntColumn> POST_Y = ColumnKey.ofInt("smogfront.guard.post-y", 0, ColumnReset.ON_ALLOCATE);
    private static final @NotNull ColumnKey<IntColumn> STATE = ColumnKey.ofInt("smogfront.guard.state", STANDING, ColumnReset.ON_ALLOCATE);
    private static final @NotNull ColumnKey<BooleanColumn> STEPPED_OUT = ColumnKey.ofBoolean("smogfront.guard.stepped-out", false,
                                                                                             ColumnReset.ON_ALLOCATE);

    private static <T> @NotNull T requireAttached(@Nullable T value) {
        if (value == null) {
            throw Exceptions.newIllegalStateException("The guard posts are not attached.");
        }

        return value;
    }


    private @Nullable IntColumn postX;
    private @Nullable IntColumn postY;
    private @Nullable IntColumn states;
    private @Nullable BooleanColumn steppedOut;

    /**
     * Creates a {@link GuardPosts} instance.
     */
    public GuardPosts() {
        this.postX      = null;
        this.postY      = null;
        this.states     = null;
        this.steppedOut = null;
    }

    /**
     * Declares the columns this system keeps per entity; the game creates them in its pools after the columns of the game definition, in system
     * registration order. Called once per game, after every system is created and before the pools exist.
     * <p>
     * Declares the post, the state and the step out of each unit.
     *
     * @param registrar receives the columns
     */
    @Override
    public void declareColumns(@NotNull ColumnRegistrar registrar) {
        registrar.addColumn(Unit.KIND, POST_X);
        registrar.addColumn(Unit.KIND, POST_Y);
        registrar.addColumn(Unit.KIND, STATE);
        registrar.addColumn(Unit.KIND, STEPPED_OUT);
    }

    /**
     * Resolves what this system uses from the game. Called once, after every system exists.
     * <p>
     * Lets every unit that comes back onto the map take its post there ({@link #takePost}).
     *
     * @param game the game
     */
    @Override
    public void attach(@NotNull Game game) {
        EntityPool<Unit> pool = game.getPool(Unit.KIND);

        this.postX      = pool.getColumn(POST_X);
        this.postY      = pool.getColumn(POST_Y);
        this.states     = pool.getColumn(STATE);
        this.steppedOut = pool.getColumn(STEPPED_OUT);

        game.getEvents().addListener(UnitExitedContainerEvent.TYPE, event -> this.takePost(event.getUnit()));
    }


    /**
     * Returns the x coordinate of the post of a unit.
     *
     * @param unit the unit
     * @return the x coordinate in world units
     * @throws IllegalStateException if the system is not attached
     */
    public int getPostX(@NotNull Unit unit) {
        return requireAttached(this.postX).get(unit.getIndex());
    }

    /**
     * Returns the y coordinate of the post of a unit.
     *
     * @param unit the unit
     * @return the y coordinate in world units
     * @throws IllegalStateException if the system is not attached
     */
    public int getPostY(@NotNull Unit unit) {
        return requireAttached(this.postY).get(unit.getIndex());
    }

    /**
     * Sets the post of a unit.
     *
     * @param unit the unit
     * @param x    the x coordinate of the post in world units
     * @param y    the y coordinate of the post in world units
     * @throws IllegalStateException if the system is not attached
     */
    public void setPost(@NotNull Unit unit, int x, int y) {
        requireAttached(this.postX).set(unit.getIndex(), x);
        requireAttached(this.postY).set(unit.getIndex(), y);
    }

    /**
     * Returns the state of a unit towards its post.
     *
     * @param unit the unit
     * @return {@link #STANDING}, {@link #CHASING} or {@link #RETURNING}
     * @throws IllegalStateException if the system is not attached
     */
    public int getState(@NotNull Unit unit) {
        return requireAttached(this.states).get(unit.getIndex());
    }

    /**
     * Sets the state of a unit towards its post.
     *
     * @param unit  the unit
     * @param state {@link #STANDING}, {@link #CHASING} or {@link #RETURNING}
     * @throws IllegalStateException if the system is not attached
     */
    public void setState(@NotNull Unit unit, int state) {
        requireAttached(this.states).set(unit.getIndex(), state);
    }

    /**
     * Checks whether a unit already stepped out of the range of an attacker since it took its post.
     *
     * @param unit the unit
     * @return {@code true} if the unit stepped out, {@code false} otherwise
     * @throws IllegalStateException if the system is not attached
     */
    public boolean hasSteppedOut(@NotNull Unit unit) {
        return requireAttached(this.steppedOut).get(unit.getIndex());
    }

    /**
     * Sets whether a unit already stepped out of the range of an attacker since it took its post.
     *
     * @param unit       the unit
     * @param steppedOut whether the unit stepped out
     * @throws IllegalStateException if the system is not attached
     */
    public void setSteppedOut(@NotNull Unit unit, boolean steppedOut) {
        requireAttached(this.steppedOut).set(unit.getIndex(), steppedOut);
    }


    /**
     * Makes the place where a unit stands its post: the unit stands there and did not step out yet.
     *
     * @param unit the unit
     * @throws IllegalStateException if the system is not attached
     */
    public void takePost(@NotNull Unit unit) {
        this.setPost(unit, unit.getPositionX(), unit.getPositionY());
        this.setState(unit, STANDING);
        this.setSteppedOut(unit, false);
    }
}
