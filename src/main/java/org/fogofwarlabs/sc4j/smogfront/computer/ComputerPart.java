package org.fogofwarlabs.sc4j.smogfront.computer;

import org.fogofwarlabs.sc4j.engine.state.StateHash;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotReader;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotWriter;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * A part of a computer player with one job. The controller runs its parts in a fixed order at each decision
 * ({@link SmogfrontComputerController}). A part gives commands only through the world it is run with ({@link ComputerWorld}), which gives them
 * as the player's own commands.
 * <p>
 * Determinism contract: a part reads only the simulation state its player sees and draws only from the game's random source. A part that keeps
 * state between decisions mixes, writes and reads it.
 */
public interface ComputerPart {
    /**
     * Decides and gives the commands of the part's job.
     *
     * @param world the world of the part's player, refreshed for this decision
     */
    void update(@NotNull ComputerWorld world);

    /**
     * Mixes the state the part keeps between decisions into the hash.
     *
     * @param hash the hash being computed
     * @implSpec Mixes nothing.
     */
    default void contributeStateHash(@NotNull StateHash hash) {
    }

    /**
     * Writes the state the part keeps between decisions.
     *
     * @param writer the writer of the snapshot
     * @implSpec Writes nothing.
     */
    default void writeSnapshot(@NotNull StateSnapshotWriter writer) {
    }

    /**
     * Reads the state the part keeps between decisions back.
     *
     * @param reader the reader of the snapshot
     * @throws IOException if the snapshot ends early or its values do not fit
     * @implSpec Reads nothing.
     */
    default void readSnapshot(@NotNull StateSnapshotReader reader) throws IOException {
    }
}
