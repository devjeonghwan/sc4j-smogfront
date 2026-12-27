package org.fogofwarlabs.sc4j.smogfront.computer;

import org.fogofwarlabs.sc4j.engine.state.StateHash;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotReader;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotWriter;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * Counts what a computer player did ({@link ComputerDeed}) and keeps the tick of its last command.
 */
public final class ComputerTally {
    private static final @NotNull ComputerDeed @NotNull [] DEEDS = ComputerDeed.values();

    private final int @NotNull [] counts;

    private int lastCommandTick;

    /**
     * Creates a {@link ComputerTally} instance without counts.
     */
    public ComputerTally() {
        this.counts = new int[DEEDS.length];

        this.lastCommandTick = 0;
    }

    /**
     * Returns how often the player did a deed.
     *
     * @param deed the deed
     * @return the count
     */
    public int getCount(@NotNull ComputerDeed deed) {
        return this.counts[deed.ordinal()];
    }

    /**
     * @return the tick of the player's last command, {@code 0} before the first
     */
    public int getLastCommandTick() {
        return this.lastCommandTick;
    }


    /**
     * Counts a deed.
     *
     * @param deed the deed
     */
    public void count(@NotNull ComputerDeed deed) {
        this.counts[deed.ordinal()]++;
    }

    /**
     * Counts a command given at a tick.
     *
     * @param tick the tick
     */
    public void countCommand(int tick) {
        this.counts[ComputerDeed.COMMAND.ordinal()]++;

        this.lastCommandTick = tick;
    }


    /**
     * Mixes the counts and the tick of the last command into the hash.
     *
     * @param hash the hash being computed
     */
    public void contributeStateHash(@NotNull StateHash hash) {
        for (int index = 0; index < this.counts.length; index++) {
            hash.mix(this.counts[index]);
        }

        hash.mix(this.lastCommandTick);
    }

    /**
     * Writes the counts and the tick of the last command.
     *
     * @param writer the writer of the snapshot
     */
    public void writeSnapshot(@NotNull StateSnapshotWriter writer) {
        writer.writeInts(this.counts);
        writer.writeInt(this.lastCommandTick);
    }

    /**
     * Reads the counts and the tick of the last command back.
     *
     * @param reader the reader of the snapshot
     * @throws IOException if the snapshot ends early or its values do not fit
     */
    public void readSnapshot(@NotNull StateSnapshotReader reader) throws IOException {
        reader.readInts(this.counts);

        this.lastCommandTick = reader.readInt();
    }
}
