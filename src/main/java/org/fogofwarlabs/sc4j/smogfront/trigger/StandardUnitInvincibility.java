package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.combat.CombatSystem;
import org.fogofwarlabs.sc4j.engine.combat.UnitDamagedEvent;
import org.fogofwarlabs.sc4j.engine.combat.UnitDamagingEvent;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.entity.pool.EntityPool;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.state.StateHash;
import org.fogofwarlabs.sc4j.engine.state.StateHashContributor;
import org.fogofwarlabs.sc4j.engine.state.StateScope;
import org.fogofwarlabs.sc4j.engine.state.snapshot.SnapshotContributor;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotReader;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotWriter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.Arrays;

/**
 * Keeps the units that take no damage as references in the order they were made invincible.
 * <p>
 * A hit on such a unit deals no damage ({@link UnitDamagingEvent}); the minimum damage of the combat rules that still reaches the hit points is
 * given back after the hit ({@link UnitDamagedEvent}), so the unit keeps its hit points unless the hit was lethal.
 * <p>
 * In a game whose map is not a custom map the system listens to no event and adds nothing to the state hash or snapshot. The references
 * are part of the game's state hash and snapshot.
 */
public final class StandardUnitInvincibility implements UnitInvincibility, StateHashContributor, SnapshotContributor {
    private static final int START_CAPACITY = 4;

    private static <T> @NotNull T requireAttached(@Nullable T value) {
        if (value == null) {
            throw Exceptions.newIllegalStateException("The invincibility is not attached.");
        }

        return value;
    }


    private @Nullable EntityPool<Unit> pool;
    private @Nullable CombatSystem combat;

    private long @NotNull [] units;
    private int count;
    private long revision;

    /**
     * Creates a {@link StandardUnitInvincibility} instance without invincible units.
     */
    public StandardUnitInvincibility() {
        this.pool   = null;
        this.combat = null;

        this.units    = new long[0];
        this.count    = 0;
        this.revision = 0;
    }

    /**
     * Resolves what this system uses from the game. Called once, after every system exists.
     * <p>
     * In a game of a custom map, listens to the hits of units and registers its state.
     *
     * @param game the game
     */
    @Override
    public void attach(@NotNull Game game) {
        this.pool = game.getPool(Unit.KIND);

        if (CustomMapUtils.findData(game) == null) {
            return;
        }

        this.combat = game.getSystem(CombatSystem.KEY);

        game.getEvents().addListener(UnitDamagingEvent.TYPE, this::onDamaging);
        game.getEvents().addListener(UnitDamagedEvent.TYPE, this::onDamaged);
        game.addStateContributor(KEY.getName(), this, StateScope.SHARED);
    }


    /**
     * Tests whether a unit takes no damage.
     *
     * @param unit the unit
     * @return {@code true} if hits leave the unit's hit points as they were, {@code false} otherwise
     */
    @Override
    public boolean isInvincible(@NotNull Unit unit) {
        return this.count > 0 && this.indexOf(requireAttached(this.pool).encodeRef(unit)) >= 0;
    }

    /**
     * Makes a unit take no damage or take damage again. A game whose map is not a custom map keeps no invincible unit.
     *
     * @param unit       the unit
     * @param invincible whether hits leave the unit's hit points as they were
     */
    @Override
    public void setInvincible(@NotNull Unit unit, boolean invincible) {
        if (this.combat == null) {
            return;
        }

        long reference = requireAttached(this.pool).encodeRef(unit);
        int index = this.indexOf(reference);

        if (invincible && index < 0) {
            if (this.count == this.units.length) {
                this.units = Arrays.copyOf(this.units, Math.max(START_CAPACITY, this.count * 2));
            }

            this.units[this.count++] = reference;
            this.revision++;
        } else if (!invincible && index >= 0) {
            System.arraycopy(this.units, index + 1, this.units, index, this.count - index - 1);

            this.count--;
            this.revision++;
        }
    }

    /**
     * Mixes this part of the simulation state into the hash: the references of the invincible units.
     *
     * @param hash  the hash being computed
     * @param scope the scope of the pass, {@link StateScope#SHARED} for the shared state hash or {@link StateScope#MACHINE} for the full one
     */
    @Override
    public void contributeStateHash(@NotNull StateHash hash, @NotNull StateScope scope) {
        hash.mix(this.count);

        for (int index = 0; index < this.count; index++) {
            hash.mixLong(this.units[index]);
        }
    }

    /**
     * Tests whether this part can write its state concurrently with the other parts of its game that answer {@code true}.
     *
     * @return {@code true} always: writing the state only reads it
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
     * Writes this part of the simulation state: the references of the invincible units.
     *
     * @param writer the writer of the snapshot
     */
    @Override
    public void writeSnapshot(@NotNull StateSnapshotWriter writer) {
        writer.writeInt(this.count);

        for (int index = 0; index < this.count; index++) {
            writer.writeLong(this.units[index]);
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
            throw Exceptions.newIOException("The snapshot holds {0} invincible units.", readCount);
        }

        long[] read = new long[readCount];

        for (int index = 0; index < readCount; index++) {
            read[index] = reader.readLong();
        }

        this.units = read;
        this.count = readCount;
        this.revision++;
    }

    private int indexOf(long reference) {
        for (int index = 0; index < this.count; index++) {
            if (this.units[index] == reference) {
                return index;
            }
        }

        return -1;
    }

    private void onDamaging(@NotNull UnitDamagingEvent event) {
        if (this.isInvincible(event.getTargetUnit())) {
            event.setDamage(0);
        }
    }

    private void onDamaged(@NotNull UnitDamagedEvent event) {
        Unit target = event.getTargetUnit();
        CombatSystem attachedCombat = this.combat;

        if (attachedCombat != null && !event.isLethal() && this.isInvincible(target)) {
            attachedCombat.setHitPoints(target, event.getPreviousHitPoints());
        }
    }
}
