package org.fogofwarlabs.sc4j.smogfront.client.net;

import org.fogofwarlabs.sc4j.engine.game.MapReference;
import org.fogofwarlabs.sc4j.engine.net.room.RoomSession;
import org.fogofwarlabs.sc4j.net.discovery.FoundRoom;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.List;

/**
 * Finds and opens the rooms of one network for its screen ({@link RoomListScene}): the local network ({@link LanRoomSource}) and
 * Beacon.Link ({@link LinkRoomSource}). The source searches by itself and never blocks; its owner updates it each frame and closes it when
 * the screen is left.
 *
 * @param <A> the type of the network's addresses
 */
public interface RoomSource<A> extends AutoCloseable {
    /**
     * @return the name of the network, the title of its screen
     */
    @NotNull String getTitle();

    /**
     * @return the short line that says what the source does or why it finds nothing, such as that it is connecting
     */
    @NotNull String getStatus();

    /**
     * @return the name of the account the person plays under, or {@code null} for the name the person typed
     */
    @Nullable String findAccountName();

    /**
     * @return {@code true} if a room can be created or joined on the network, {@code false} otherwise
     */
    boolean isReady();

    /**
     * @return the rooms the last search found, those this machine can join first
     */
    @NotNull List<@NotNull FoundRoom<A>> getRooms();

    /**
     * Carries out the work of the source: its network and its searches.
     */
    void update();

    /**
     * Starts a new search at once.
     */
    void refresh();

    /**
     * Creates a room on the network with this machine as its host.
     *
     * @param name      the name of the person at this machine
     * @param roomName  the name of the room
     * @param password  the password a guest must give, empty for none
     * @param map       the map of the room
     * @param observers the number of members the room takes beside its slots
     * @return the created {@link RoomSession} instance, closed by the caller
     * @throws IOException if the room cannot be opened on the network
     */
    @NotNull RoomSession<A> host(@NotNull String name, @NotNull String roomName, @NotNull String password, @NotNull MapReference map, int observers) throws IOException;

    /**
     * Joins a room the source found.
     *
     * @param name     the name of the person at this machine
     * @param found    the room
     * @param password the typed password, empty for a room without one
     * @return the created {@link RoomSession} instance, closed by the caller
     * @throws IOException if the network cannot be opened
     */
    @NotNull RoomSession<A> join(@NotNull String name, @NotNull FoundRoom<A> found, @NotNull String password) throws IOException;

    /**
     * Closes the source: its searches and what it still holds of its network.
     */
    @Override
    void close();
}
