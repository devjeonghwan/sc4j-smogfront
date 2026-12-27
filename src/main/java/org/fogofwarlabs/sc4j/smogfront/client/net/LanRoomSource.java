package org.fogofwarlabs.sc4j.smogfront.client.net;

import org.fogofwarlabs.sc4j.base.exception.IgnoreException;
import org.fogofwarlabs.sc4j.base.identity.SessionIdentity;
import org.fogofwarlabs.sc4j.base.log.Logger;
import org.fogofwarlabs.sc4j.engine.game.MapReference;
import org.fogofwarlabs.sc4j.engine.mod.ModRun;
import org.fogofwarlabs.sc4j.engine.net.lobby.RoomState;
import org.fogofwarlabs.sc4j.engine.net.room.RoomSession;
import org.fogofwarlabs.sc4j.engine.net.room.RoomSessionFactory;
import org.fogofwarlabs.sc4j.net.NetworkClock;
import org.fogofwarlabs.sc4j.net.discovery.FoundRoom;
import org.fogofwarlabs.sc4j.net.discovery.LanRoomDirectory;
import org.fogofwarlabs.sc4j.net.discovery.RoomJoin;
import org.fogofwarlabs.sc4j.net.discovery.RoomList;
import org.fogofwarlabs.sc4j.net.udp.LanNetwork;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.net.SmogfrontRoomRules;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;

/**
 * Finds and opens the rooms of the local network: a search asks this computer and the broadcast address of every network interface
 * ({@link LanRoomDirectory}) again every {@value #SEARCH_INTERVAL_MILLIS} milliseconds. A room of this computer answers on both ways; the
 * list shows it once, at the address of the network interface.
 * <p>
 * A hosted room binds the engine's default port and a joined room any free port, on every address of this computer.
 */
public final class LanRoomSource implements RoomSource<InetSocketAddress> {
    /**
     * The time between the starts of two searches, in milliseconds.
     */
    public static final long SEARCH_INTERVAL_MILLIS = 2000;

    private static final @NotNull Logger LOGGER = Logger.of(LanRoomSource.class);

    private final @NotNull SessionIdentity identity;
    private final @NotNull RoomSessionFactory factory;
    private final @NotNull SmogfrontRoomRules rules;
    private final @NotNull GameTexts texts;

    private @Nullable LanNetwork network;
    private @Nullable LanRoomDirectory directory;
    private @Nullable RoomList<InetSocketAddress> list;

    private boolean searched;

    /**
     * Creates a {@link LanRoomSource} instance and starts its first search on any free port of this computer.
     *
     * @param run     the mod's run, whose identity the rooms share
     * @param factory the factory of the room sessions
     * @param rules   the rules of a hosted room
     * @param texts   the game's texts
     */
    public LanRoomSource(@NotNull ModRun run, @NotNull RoomSessionFactory factory, @NotNull SmogfrontRoomRules rules, @NotNull GameTexts texts) {
        this.identity = run.getIdentity();
        this.factory  = factory;
        this.rules    = rules;
        this.texts    = texts;

        this.network   = null;
        this.directory = null;
        this.list      = null;

        this.searched = false;

        try {
            LanNetwork opened = LanNetwork.open(new InetSocketAddress(0));
            LanRoomDirectory created = new LanRoomDirectory(opened, NetworkClock.SYSTEM, this.identity);

            this.network   = opened;
            this.directory = created;
            this.list      = new RoomList<>(created, NetworkClock.SYSTEM, SEARCH_INTERVAL_MILLIS);
        } catch (IOException exception) {
            LOGGER.warning("LOCAL NETWORK NOT OPENED: {0}", exception.getMessage());
        }
    }

    /**
     * @return the name of the network, the title of its screen
     */
    @Override
    public @NotNull String getTitle() {
        return this.texts.get(GameText.NETWORK_LOCAL);
    }

    /**
     * @return the short line that says what the source does or why it finds nothing, such as that it is connecting
     */
    @Override
    public @NotNull String getStatus() {
        int count = this.getRooms().size();

        if (this.list == null) {
            return this.texts.get(GameText.NETWORK_LOCAL_UNAVAILABLE);
        }

        if (!this.searched) {
            return this.texts.get(GameText.NETWORK_SEARCHING);
        }

        if (count == 0) {
            return this.texts.get(GameText.NETWORK_NO_ROOMS);
        }

        return count == 1 ? this.texts.get(GameText.NETWORK_ONE_ROOM) : this.texts.format(GameText.NETWORK_ROOMS, count);
    }

    /**
     * @return the name of the account the person plays under, or {@code null} for the name the person typed
     */
    @Override
    public @Nullable String findAccountName() {
        return null;
    }

    /**
     * @return {@code true} if a room can be created or joined on the network, {@code false} otherwise
     */
    @Override
    public boolean isReady() {
        return this.list != null;
    }

    /**
     * Returns the rooms the last search found, those this machine can join first.
     * <p>
     * A room found at two addresses, as one of this computer is, shows once: at the address that is not the loopback address.
     *
     * @return the rooms
     */
    @Override
    public @NotNull List<@NotNull FoundRoom<InetSocketAddress>> getRooms() {
        RoomList<InetSocketAddress> current = this.list;
        List<FoundRoom<InetSocketAddress>> rooms = new ArrayList<>();

        if (current == null) {
            return rooms;
        }

        for (FoundRoom<InetSocketAddress> found : current.getRooms()) {
            int same = -1;

            for (int index = 0; index < rooms.size() && same < 0; index++) {
                FoundRoom<InetSocketAddress> listed = rooms.get(index);

                if (listed.getNumber() == found.getNumber() && listed.getHost().getPort() == found.getHost().getPort() &&
                    listed.getDescription().getRoomName().equals(found.getDescription().getRoomName())) {
                    same = index;
                }
            }

            if (same < 0) {
                rooms.add(found);
            } else if (rooms.get(same).getHost().getAddress().isLoopbackAddress()) {
                rooms.set(same, found);
            }
        }

        return rooms;
    }


    /**
     * Carries out the work of the source: its network and its searches.
     */
    @Override
    public void update() {
        LanRoomDirectory current = this.directory;
        RoomList<InetSocketAddress> rooms = this.list;

        if (current == null || rooms == null) {
            return;
        }

        try {
            current.poll();
        } catch (IOException exception) {
            LOGGER.warning("LOCAL NETWORK SEARCH FAILED: {0}", exception.getMessage());
        }

        this.searched = rooms.update() || this.searched;
    }

    /**
     * Starts a new search at once.
     */
    @Override
    public void refresh() {
        RoomList<InetSocketAddress> rooms = this.list;

        if (rooms != null) {
            rooms.refresh();
        }
    }

    /**
     * Creates a room on the network with this machine as its host.
     *
     * @param name      the name of the person at this machine
     * @param roomName  the name of the room
     * @param password  the password a guest must give, empty for none
     * @param map       the map of the room
     * @param observers the number of members the room takes beside its slots
     * @return the created {@link RoomSession} instance, closed by the caller
     * @throws IOException if the room cannot be opened on the network, for example while another room of this computer holds the port
     */
    @Override
    public @NotNull RoomSession<InetSocketAddress> host(@NotNull String name, @NotNull String roomName, @NotNull String password,
                                                        @NotNull MapReference map, int observers) throws IOException {
        RoomState room = this.rules.createRoom(map, observers);
        LanNetwork hosting = LanNetwork.open(new InetSocketAddress(LanNetwork.DEFAULT_PORT));

        return this.factory.host(hosting, this.rules, room, name, password, new LanRoomDirectory(hosting, NetworkClock.SYSTEM, this.identity),
                                 roomName);
    }

    /**
     * Joins a room the source found.
     *
     * @param name     the name of the person at this machine
     * @param found    the room
     * @param password the typed password, empty for a room without one
     * @return the created {@link RoomSession} instance, closed by the caller
     * @throws IOException if the network cannot be opened
     */
    @Override
    public @NotNull RoomSession<InetSocketAddress> join(@NotNull String name, @NotNull FoundRoom<InetSocketAddress> found, @NotNull String password) throws IOException {
        return this.factory.join(LanNetwork.open(new InetSocketAddress(0)), RoomJoin.direct(found.getHost(), password), name);
    }


    /**
     * Closes the source: its searches and what it still holds of its network.
     */
    @Override
    public void close() {
        LanRoomDirectory current = this.directory;
        LanNetwork opened = this.network;

        this.network   = null;
        this.directory = null;
        this.list      = null;

        IgnoreException.execute(
                () -> {
                    if (current != null) {
                        current.close();
                    }
                },
                () -> {
                    if (opened != null) {
                        opened.close();
                    }
                }
        );
    }
}
