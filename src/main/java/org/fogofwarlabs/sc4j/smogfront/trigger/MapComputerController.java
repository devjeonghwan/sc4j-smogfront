package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.fogofwarlabs.sc4j.engine.computer.ComputerController;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.state.StateHash;
import org.fogofwarlabs.sc4j.engine.state.StateHashContributor;
import org.fogofwarlabs.sc4j.engine.state.StateScope;
import org.fogofwarlabs.sc4j.engine.state.snapshot.SnapshotContributor;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotReader;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotWriter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * Controls a computer player of a custom map: the map's triggers play it, and they can turn the game's own computer player on for it.
 * <p>
 * The controller starts turned off. While it is on it lets the computer player it wraps decide; a player without such a computer player
 * (one without faction) does nothing either way. Whether it is on, and the state of the computer player it wraps, are part of the game's state
 * hash and snapshot.
 */
public final class MapComputerController implements ComputerController, StateHashContributor, SnapshotContributor {
    private final @NotNull Player player;
    private final @Nullable ComputerController computer;

    private boolean on;

    /**
     * Creates a {@link MapComputerController} instance that is turned off.
     *
     * @param player   the player the controller plays
     * @param computer the game's own computer player of the player, or {@code null} for none
     */
    public MapComputerController(@NotNull Player player, @Nullable ComputerController computer) {
        this.player   = player;
        this.computer = computer;

        this.on = false;
    }

    /**
     * @return the player this controller plays
     */
    @Override
    public @NotNull Player getPlayer() {
        return this.player;
    }

    /**
     * @return {@code true} if the game's own computer player decides for the player, {@code false} if only the triggers play it
     */
    public boolean isOn() {
        return this.on;
    }

    /**
     * Turns the game's own computer player of the player on or off.
     *
     * @param on whether the game's own computer player decides for the player
     */
    public void setOn(boolean on) {
        this.on = on;
    }

    /**
     * Runs the decisions of this computer player in its system's tick phase.
     * <p>
     * Lets the wrapped computer player decide while the controller is on.
     *
     * @param game the game
     */
    @Override
    public void update(@NotNull Game game) {
        ComputerController wrapped = this.computer;

        if (this.on && wrapped != null) {
            wrapped.update(game);
        }
    }

    /**
     * Mixes this part of the simulation state into the hash: whether the controller is on and the state of the computer player.
     *
     * @param hash  the hash being computed
     * @param scope the scope of the pass, {@link StateScope#SHARED} for the shared state hash or {@link StateScope#MACHINE} for the full one
     */
    @Override
    public void contributeStateHash(@NotNull StateHash hash, @NotNull StateScope scope) {
        hash.mixBoolean(this.on);

        if (this.computer instanceof StateHashContributor contributor) {
            contributor.contributeStateHash(hash, scope);
        }
    }

    /**
     * Checks whether this part holds state its shared pass leaves out.
     *
     * @return {@code true} if the computer player holds such state, {@code false} otherwise
     */
    @Override
    public boolean hasMachineState() {
        return this.computer instanceof StateHashContributor contributor && contributor.hasMachineState();
    }

    /**
     * Tests whether this part can write and read its state in its game.
     *
     * @return {@code true} if the computer player can write and read its state, {@code false} otherwise
     */
    @Override
    public boolean canSnapshot() {
        return this.computer == null || SnapshotContributor.isSnapshotReady(this.computer);
    }

    /**
     * Tests whether this part can write its state concurrently with the other parts of its game that answer {@code true}.
     *
     * @return {@code true} if the computer player can write its state so, {@code false} otherwise
     */
    @Override
    public boolean canCaptureConcurrently() {
        return this.computer == null || SnapshotContributor.isConcurrentCaptureReady(this.computer);
    }

    /**
     * Writes this part of the simulation state: whether the controller is on and the state of the computer player.
     *
     * @param writer the writer of the snapshot
     */
    @Override
    public void writeSnapshot(@NotNull StateSnapshotWriter writer) {
        writer.writeBoolean(this.on);

        if (this.computer instanceof SnapshotContributor contributor) {
            contributor.writeSnapshot(writer);
        }
    }

    /**
     * Reads this part of the simulation state back, replacing the current values.
     *
     * @param reader the reader of the snapshot
     * @throws IOException if the snapshot ends early or does not fit the computer player
     */
    @Override
    public void readSnapshot(@NotNull StateSnapshotReader reader) throws IOException {
        this.on = reader.readBoolean();

        if (this.computer instanceof SnapshotContributor contributor) {
            contributor.readSnapshot(reader);
        }
    }
}
