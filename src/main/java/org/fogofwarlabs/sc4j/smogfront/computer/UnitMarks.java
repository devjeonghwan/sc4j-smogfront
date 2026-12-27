package org.fogofwarlabs.sc4j.smogfront.computer;

import org.fogofwarlabs.sc4j.engine.entity.EntityRef;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.entity.pool.EntityPool;
import org.fogofwarlabs.sc4j.engine.state.StateHash;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotReader;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotWriter;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * Keeps one mark per unit: the job a computer player gave it. A mark names its unit by reference, so the mark of a removed unit is gone and a
 * new unit in the same pool slot has none.
 */
public final class UnitMarks {
    /**
     * The mark of a unit without job.
     */
    public static final int NONE = 0;
    /**
     * The mark of a unit that scouts.
     */
    public static final int SCOUT = 1;
    /**
     * The mark of a unit of a raid.
     */
    public static final int RAIDER = 2;
    /**
     * The mark of a worker that goes to shut a device down.
     */
    public static final int STOPPER = 3;
    /**
     * The mark of a producer whose rally target is set.
     */
    public static final int RALLIED = 4;
    /**
     * The mark of a worker that repairs or helps to build.
     */
    public static final int MENDER = 5;
    /**
     * The mark of a unit that goes to a station for another module.
     */
    public static final int FITTER = 6;
    /**
     * The mark of a worker that gathers from wrecks.
     */
    public static final int SALVAGER = 7;
    /**
     * The mark of an army unit that goes to place a building or builds it.
     */
    public static final int BUILDER = 8;
    /**
     * The mark of a unit that carries units or lifts wrecks.
     */
    public static final int CARRIER = 9;
    /**
     * The mark of an army unit that uses an ability.
     */
    public static final int CASTER = 10;

    private final @NotNull EntityPool<Unit> pool;

    private final long @NotNull [] references;
    private final int @NotNull [] marks;

    /**
     * Creates a {@link UnitMarks} instance without marks.
     *
     * @param pool the unit pool of the game
     */
    public UnitMarks(@NotNull EntityPool<Unit> pool) {
        this.pool = pool;

        this.references = new long[pool.getCapacity() + 1];
        this.marks      = new int[pool.getCapacity() + 1];
    }

    /**
     * Returns the mark of a unit.
     *
     * @param unit the unit
     * @return the mark, {@link #NONE} for a unit without
     */
    public int get(@NotNull Unit unit) {
        int index = unit.getIndex();

        return this.references[index] == this.pool.encodeRef(unit) ? this.marks[index] : NONE;
    }

    /**
     * Sets the mark of a unit.
     *
     * @param unit the unit
     * @param mark the mark, {@link #NONE} to remove it
     */
    public void set(@NotNull Unit unit, int mark) {
        int index = unit.getIndex();

        this.references[index] = mark != NONE ? this.pool.encodeRef(unit) : EntityRef.NONE;
        this.marks[index]      = mark;
    }


    /**
     * Mixes the marks into the hash.
     *
     * @param hash the hash being computed
     */
    public void contributeStateHash(@NotNull StateHash hash) {
        for (int index = 0; index < this.marks.length; index++) {
            if (this.marks[index] != NONE) {
                hash.mix(index);
                hash.mixLong(this.references[index]);
                hash.mix(this.marks[index]);
            }
        }
    }

    /**
     * Writes the marks.
     *
     * @param writer the writer of the snapshot
     */
    public void writeSnapshot(@NotNull StateSnapshotWriter writer) {
        writer.writeLongs(this.references);
        writer.writeInts(this.marks);
    }

    /**
     * Reads the marks back.
     *
     * @param reader the reader of the snapshot
     * @throws IOException if the snapshot ends early or its values do not fit
     */
    public void readSnapshot(@NotNull StateSnapshotReader reader) throws IOException {
        reader.readLongs(this.references);
        reader.readInts(this.marks);
    }
}
