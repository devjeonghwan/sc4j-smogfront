package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.collision.UnitBlockingEvent;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.entity.pool.EntityPool;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.movement.MovementSystem;
import org.fogofwarlabs.sc4j.engine.state.StateHash;
import org.fogofwarlabs.sc4j.engine.state.StateHashContributor;
import org.fogofwarlabs.sc4j.engine.state.StateScope;
import org.fogofwarlabs.sc4j.engine.state.snapshot.SnapshotContributor;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotReader;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotWriter;
import org.fogofwarlabs.sc4j.smogfront.movement.TrafficSystem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.Arrays;

/**
 * Keeps the changed units as references with their speed and whether they pass units, in the order they were changed. References of units that
 * left the game go at the next change.
 * <p>
 * A passing unit neither blocks the units in its way nor is blocked by them ({@link UnitBlockingEvent}), unless it stands
 * ({@link TrafficSystem#isStanding}) or the other unit is a structure.
 * <p>
 * In a game whose map is not a custom map nothing changes. The changed units are part of the game's state hash and snapshot; a game without
 * a changed unit adds nothing to the hash.
 */
public final class StandardUnitMobility implements UnitMobility, StateHashContributor, SnapshotContributor {
    private static final int START_CAPACITY = 4;

    private @Nullable EntityPool<Unit> pool;
    private @Nullable MovementSystem movement;
    private @Nullable TrafficSystem traffic;

    private long @NotNull [] units;
    private int @NotNull [] percents;
    private boolean @NotNull [] passing;
    private int count;
    private long revision;

    /**
     * Creates a {@link StandardUnitMobility} instance without changed units.
     */
    public StandardUnitMobility() {
        this.pool     = null;
        this.movement = null;
        this.traffic  = null;

        this.units    = new long[0];
        this.percents = new int[0];
        this.passing  = new boolean[0];
        this.count    = 0;
        this.revision = 0;
    }

    /**
     * Resolves what this system uses from the game. Called once, after every system exists.
     * <p>
     * In a game of a custom map, registers its state.
     *
     * @param game the game
     */
    @Override
    public void attach(@NotNull Game game) {
        if (CustomMapUtils.findData(game) == null) {
            return;
        }

        this.pool     = game.getPool(Unit.KIND);
        this.movement = game.getSystem(MovementSystem.KEY);
        this.traffic  = game.getSystem(TrafficSystem.KEY);

        game.getEvents().addListener(UnitBlockingEvent.TYPE, this::onUnitBlocking);
        game.addStateContributor(KEY.getName(), this, StateScope.SHARED);
    }


    /**
     * Returns the speed of a unit.
     *
     * @param unit the unit
     * @return the speed in percent, {@link #NORMAL_SPEED} for a unit the map did not change
     */
    @Override
    public int getSpeed(@NotNull Unit unit) {
        int index = this.indexOf(unit);

        return index >= 0 ? this.percents[index] : NORMAL_SPEED;
    }

    /**
     * Changes the top speed of a unit until it is changed again or the unit leaves the game. In a game whose map is not a custom map nothing
     * changes.
     *
     * @param unit    the unit
     * @param percent the speed in percent, clamped to {@code 1} to {@link #MAXIMUM_SPEED}
     */
    @Override
    public void setSpeed(@NotNull Unit unit, int percent) {
        this.change(unit, Math.clamp(percent, 1, MAXIMUM_SPEED), this.isPassing(unit));
    }

    /**
     * Tests whether a unit passes the units in its way.
     *
     * @param unit the unit
     * @return {@code true} if the unit passes them, {@code false} otherwise
     */
    @Override
    public boolean isPassing(@NotNull Unit unit) {
        int index = this.indexOf(unit);

        return index >= 0 && this.passing[index];
    }

    /**
     * Lets a unit pass the units in its way and be passed by them while it moves, structures excepted, until it is changed again or the unit
     * leaves the game. A unit under it makes room when it stands. In a game whose map is not a custom map nothing changes.
     *
     * @param unit        the unit
     * @param passingUnit {@code true} to pass units, {@code false} for the usual collision
     */
    @Override
    public void setPassing(@NotNull Unit unit, boolean passingUnit) {
        this.change(unit, this.getSpeed(unit), passingUnit);
    }

    /**
     * Mixes this part of the simulation state into the hash: the references of the changed units, their speeds and whether they pass units.
     *
     * @param hash  the hash being computed
     * @param scope the scope of the pass, {@link StateScope#SHARED} for the shared state hash or {@link StateScope#MACHINE} for the full one
     */
    @Override
    public void contributeStateHash(@NotNull StateHash hash, @NotNull StateScope scope) {
        for (int index = 0; index < this.count; index++) {
            hash.mixLong(this.units[index]);
            hash.mix(this.percents[index]);
            hash.mix(this.passing[index] ? 1 : 0);
        }
    }

    /**
     * Tests whether this part can write its state concurrently with the other parts of its game that answer {@code true}.
     *
     * @return {@code true}
     */
    @Override
    public boolean canCaptureConcurrently() {
        return true;
    }

    /**
     * Returns the revision of the values this part writes.
     *
     * @return the number of changes and snapshots read so far
     */
    @Override
    public long getSnapshotRevision() {
        return this.revision;
    }

    /**
     * Writes this part of the simulation state: the references of the changed units, their speeds and whether they pass units.
     *
     * @param writer the writer of the snapshot
     */
    @Override
    public void writeSnapshot(@NotNull StateSnapshotWriter writer) {
        writer.writeInt(this.count);

        for (int index = 0; index < this.count; index++) {
            writer.writeLong(this.units[index]);
            writer.writeInt(this.percents[index]);
            writer.writeBoolean(this.passing[index]);
        }
    }

    /**
     * Reads this part of the simulation state back, replacing the current values.
     *
     * @param reader the reader of the snapshot
     * @throws IOException if the snapshot ends early
     */
    @Override
    public void readSnapshot(@NotNull StateSnapshotReader reader) throws IOException {
        int readCount = reader.readInt();

        if (readCount < 0) {
            throw Exceptions.newIOException("The snapshot holds {0} units with a changed mobility.", readCount);
        }

        long[] readUnits = new long[readCount];
        int[] readPercents = new int[readCount];
        boolean[] readPassing = new boolean[readCount];

        for (int index = 0; index < readCount; index++) {
            readUnits[index]    = reader.readLong();
            readPercents[index] = reader.readInt();
            readPassing[index]  = reader.readBoolean();
        }

        this.units    = readUnits;
        this.percents = readPercents;
        this.passing  = readPassing;
        this.count    = readCount;
        this.revision++;
    }

    private void onUnitBlocking(@NotNull UnitBlockingEvent event) {
        if (this.count > 0 && (this.isPassedBy(event.getUnit(), event.getOtherUnit()) || this.isPassedBy(event.getOtherUnit(), event.getUnit()))) {
            event.setBlocking(false);
        }
    }

    /**
     * Checks whether a unit passes another one: it is a passing unit on the move and the other is no structure.
     */
    private boolean isPassedBy(@NotNull Unit unit, @NotNull Unit other) {
        TrafficSystem attachedTraffic = this.traffic;

        return attachedTraffic != null && this.isPassing(unit) && !attachedTraffic.isStanding(unit) && !attachedTraffic.isStructure(other);
    }

    private void change(@NotNull Unit unit, int percent, boolean passingUnit) {
        EntityPool<Unit> attachedPool = this.pool;
        MovementSystem attachedMovement = this.movement;

        if (attachedPool == null || attachedMovement == null) {
            return;
        }

        this.remove(attachedPool, attachedPool.encodeRef(unit));

        if (percent != NORMAL_SPEED || passingUnit) {
            if (this.count == this.units.length) {
                int capacity = Math.max(START_CAPACITY, this.count * 2);

                this.units    = Arrays.copyOf(this.units, capacity);
                this.percents = Arrays.copyOf(this.percents, capacity);
                this.passing  = Arrays.copyOf(this.passing, capacity);
            }

            this.units[this.count]    = attachedPool.encodeRef(unit);
            this.percents[this.count] = percent;
            this.passing[this.count]  = passingUnit;
            this.count++;
        }

        this.revision++;

        attachedMovement.recalculateSpeed(unit);
    }

    private int indexOf(@NotNull Unit unit) {
        EntityPool<Unit> attachedPool = this.pool;

        if (attachedPool == null || this.count == 0) {
            return -1;
        }

        long reference = attachedPool.encodeRef(unit);

        for (int index = 0; index < this.count; index++) {
            if (this.units[index] == reference) {
                return index;
            }
        }

        return -1;
    }

    /**
     * Removes the entry of a reference and those of the units that left the game.
     */
    private void remove(@NotNull EntityPool<Unit> attachedPool, long reference) {
        int kept = 0;

        for (int index = 0; index < this.count; index++) {
            if (this.units[index] != reference && attachedPool.resolveEncoded(this.units[index]) != null) {
                this.units[kept]    = this.units[index];
                this.percents[kept] = this.percents[index];
                this.passing[kept]  = this.passing[index];
                kept++;
            }
        }

        this.count = kept;
    }
}
