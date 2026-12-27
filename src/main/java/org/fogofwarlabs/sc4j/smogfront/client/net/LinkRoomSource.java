package org.fogofwarlabs.sc4j.smogfront.client.net;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.base.exception.IgnoreException;
import org.fogofwarlabs.sc4j.base.log.Logger;
import org.fogofwarlabs.sc4j.beaconlink.api.*;
import org.fogofwarlabs.sc4j.beaconlink.api.community.CommunitySession;
import org.fogofwarlabs.sc4j.beaconlink.api.community.PlayerStatus;
import org.fogofwarlabs.sc4j.engine.game.MapReference;
import org.fogofwarlabs.sc4j.engine.mod.ModRun;
import org.fogofwarlabs.sc4j.engine.net.lobby.RoomState;
import org.fogofwarlabs.sc4j.engine.net.room.RoomSession;
import org.fogofwarlabs.sc4j.engine.net.room.RoomSessionFactory;
import org.fogofwarlabs.sc4j.net.NetworkClock;
import org.fogofwarlabs.sc4j.net.discovery.FoundRoom;
import org.fogofwarlabs.sc4j.net.discovery.RoomJoin;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.net.SmogfrontRoomRules;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Finds and opens the rooms of Beacon.Link, which the run offers when it was started with first peers. The source opens a Beacon.Link
 * session when it is created and polls it; once a peer registered the session, it searches the rooms again every
 * {@value #SEARCH_INTERVAL_MILLIS} milliseconds. Its status says whether it is connecting, connected or without peers. A created or joined
 * room takes the session over, which shows the person in a room from then on; the source then holds none. In a run with a Beacon.Link account
 * the person plays under the account's name.
 */
public final class LinkRoomSource implements RoomSource<LinkParticipant> {
    /**
     * The time between the starts of two searches, in milliseconds.
     */
    public static final long SEARCH_INTERVAL_MILLIS = 3000;
    /**
     * The name of the network.
     */
    public static final @NotNull String TITLE = "Beacon.Link";

    private static final @NotNull Logger LOGGER = Logger.of(LinkRoomSource.class);

    private static final @NotNull String CLOSED = "The Beacon.Link session is closed.";

    /**
     * Shows the person at this machine in a game, if a room runs over Beacon.Link.
     *
     * @param room the room whose game starts
     */
    public static void showInGame(@NotNull RoomSession<?> room) {
        if (room.getNetwork() instanceof LinkNetwork network) {
            network.getSession().getCommunity().setStatus(PlayerStatus.IN_GAME);
        }
    }


    private final @NotNull RoomSessionFactory factory;
    private final @NotNull SmogfrontRoomRules rules;
    private final @NotNull GameTexts texts;
    private final @Nullable LinkAccount account;

    private @Nullable BeaconLinkSession session;
    private @Nullable LinkRoomSearch search;
    private long searchMillis;

    private @NotNull List<@NotNull FoundRoom<LinkParticipant>> rooms;

    /**
     * Creates a {@link LinkRoomSource} instance and opens its Beacon.Link session, if the run offers Beacon.Link.
     *
     * @param run     the mod's run, which offers Beacon.Link
     * @param factory the factory of the room sessions
     * @param rules   the rules of a hosted room
     * @param texts   the game's texts
     */
    public LinkRoomSource(@NotNull ModRun run, @NotNull RoomSessionFactory factory, @NotNull SmogfrontRoomRules rules, @NotNull GameTexts texts) {
        BeaconLink beaconLink = run.getServices().findBeaconLink();

        this.factory = factory;
        this.rules   = rules;
        this.texts   = texts;
        this.account = beaconLink == null ? null : beaconLink.getAccount();

        this.session      = null;
        this.search       = null;
        this.searchMillis = 0;

        this.rooms = List.of();

        if (beaconLink == null) {
            return;
        }

        try {
            this.session = beaconLink.open();
        } catch (IOException | IllegalArgumentException exception) {
            LOGGER.warning("BEACON.LINK NOT OPENED: {0}", exception.getMessage());
        }
    }

    /**
     * @return the name of the network, the title of its screen
     */
    @Override
    public @NotNull String getTitle() {
        return TITLE;
    }

    /**
     * Returns the short line that says what the source does or why it finds nothing, such as that it is connecting.
     * <p>
     * Beacon.Link is off without a session, connecting until a peer registered the session, without peers when none can be reached, and
     * connected otherwise.
     *
     * @return the line
     */
    @Override
    public @NotNull String getStatus() {
        BeaconLinkSession current = this.session;

        if (current == null) {
            return this.texts.get(GameText.NETWORK_LINK_OFF);
        }

        if (current.getObservedAddress() != null) {
            return this.texts.get(GameText.NETWORK_CONNECTED);
        }

        return this.texts.get(current.getFailure() != null ? GameText.NETWORK_NO_PEERS : GameText.NETWORK_CONNECTING);
    }

    /**
     * @return the name of the account the person plays under, or {@code null} for the name the person typed
     */
    @Override
    public @Nullable String findAccountName() {
        LinkAccount current = this.account;

        return current != null ? current.getTaggedName() : null;
    }

    /**
     * @return {@code true} if a room can be created or joined on the network, {@code false} otherwise
     */
    @Override
    public boolean isReady() {
        BeaconLinkSession current = this.session;

        return current != null && current.getObservedAddress() != null;
    }

    /**
     * @return the rooms the last search found, those this machine can join first
     */
    @Override
    public @NotNull List<@NotNull FoundRoom<LinkParticipant>> getRooms() {
        return this.rooms;
    }

    /**
     * Returns the community of the session: its players, channels and friends.
     *
     * @return the community, or {@code null} until a peer registered the session
     */
    public @Nullable CommunitySession findCommunity() {
        BeaconLinkSession current = this.session;

        return current != null && current.getObservedAddress() != null ? current.getCommunity() : null;
    }


    /**
     * Carries out the work of the source: its network and its searches.
     */
    @Override
    public void update() {
        BeaconLinkSession current = this.session;
        LinkRoomSearch running = this.search;
        long now = NetworkClock.SYSTEM.getMillis();

        if (current == null) {
            return;
        }

        try {
            current.poll();
        } catch (IOException exception) {
            LOGGER.warning("BEACON.LINK: {0}", exception.getMessage());

            return;
        }

        if (current.getObservedAddress() == null) {
            return;
        }

        if (running != null && running.isComplete()) {
            List<FoundRoom<LinkParticipant>> found = new ArrayList<>(running.getRooms());

            found.addAll(running.getOtherRooms());

            this.rooms = found;
        }

        if (running == null || running.isComplete() && now - this.searchMillis >= SEARCH_INTERVAL_MILLIS) {
            this.search       = current.searchRooms();
            this.searchMillis = now;
        }
    }

    /**
     * Starts a new search at once.
     */
    @Override
    public void refresh() {
        BeaconLinkSession current = this.session;

        if (current != null && current.getObservedAddress() != null) {
            this.search       = current.searchRooms();
            this.searchMillis = NetworkClock.SYSTEM.getMillis();
        }
    }

    /**
     * Finds the name the person plays under: the name of the run's Beacon.Link account, or the chosen name in a run without an account.
     */
    private @NotNull String findName(@NotNull String chosen) {
        LinkAccount current = this.account;

        return current != null ? current.getName() : chosen;
    }

    private @NotNull BeaconLinkSession takeSession() throws IOException {
        BeaconLinkSession current = this.session;

        if (current == null || current.getObservedAddress() == null) {
            throw Exceptions.newIOException(CLOSED);
        }

        this.session = null;
        this.search  = null;

        current.getCommunity().setStatus(PlayerStatus.IN_ROOM);

        return current;
    }

    /**
     * Creates a room on the network with this machine as its host.
     * <p>
     * The room takes the source's session over.
     *
     * @param name      the name of the person at this machine, used in a run without a Beacon.Link account
     * @param roomName  the name of the room
     * @param password  the password a guest must give, empty for none
     * @param map       the map of the room
     * @param observers the number of members the room takes beside its slots
     * @return the created {@link RoomSession} instance, closed by the caller
     * @throws IOException if the room cannot be opened on the network or the source has no registered session
     */
    @Override
    public @NotNull RoomSession<LinkParticipant> host(@NotNull String name, @NotNull String roomName, @NotNull String password,
                                                      @NotNull MapReference map, int observers) throws IOException {
        RoomState room = this.rules.createRoom(map, observers);
        LinkNetwork network = new LinkNetwork(this.takeSession());

        return this.factory.host(network, this.rules, room, this.findName(name), password, new LinkRoomDirectory(network), roomName);
    }

    /**
     * Joins a room the source found.
     * <p>
     * The room takes the source's session over.
     *
     * @param name     the name of the person at this machine, used in a run without a Beacon.Link account
     * @param found    the room
     * @param password the typed password, empty for a room without one
     * @return the created {@link RoomSession} instance, closed by the caller
     * @throws IOException if the source has no registered session
     */
    @Override
    public @NotNull RoomSession<LinkParticipant> join(@NotNull String name, @NotNull FoundRoom<LinkParticipant> found, @NotNull String password) throws IOException {
        LinkNetwork network = new LinkNetwork(this.takeSession());
        RoomJoin<LinkParticipant> join;

        try {
            join = new LinkRoomDirectory(network).join(found, password);
        } catch (RuntimeException exception) {
            network.close();

            throw exception;
        }

        return this.factory.join(network, join, this.findName(name));
    }


    /**
     * Closes the source: its searches and what it still holds of its network.
     */
    @Override
    public void close() {
        BeaconLinkSession current = this.session;

        this.session = null;
        this.search  = null;

        if (current != null) {
            IgnoreException.execute(
                    current::close
            );
        }
    }
}
