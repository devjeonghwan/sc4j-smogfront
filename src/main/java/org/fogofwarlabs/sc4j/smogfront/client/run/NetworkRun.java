package org.fogofwarlabs.sc4j.smogfront.client.run;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.base.exception.IgnoreException;
import org.fogofwarlabs.sc4j.base.log.Logger;
import org.fogofwarlabs.sc4j.engine.app.SceneClient;
import org.fogofwarlabs.sc4j.engine.app.scene.SceneSession;
import org.fogofwarlabs.sc4j.engine.client.game.GameScreen;
import org.fogofwarlabs.sc4j.engine.client.hud.WaitingDialog;
import org.fogofwarlabs.sc4j.engine.command.CommandSink;
import org.fogofwarlabs.sc4j.engine.command.SurrenderCommand;
import org.fogofwarlabs.sc4j.engine.file.GameRecording;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.game.PlayerDepartedEvent;
import org.fogofwarlabs.sc4j.engine.game.PlayerOutcome;
import org.fogofwarlabs.sc4j.engine.lockstep.DepartureKind;
import org.fogofwarlabs.sc4j.engine.lockstep.LockstepPeer;
import org.fogofwarlabs.sc4j.engine.lockstep.PeerDeparture;
import org.fogofwarlabs.sc4j.engine.net.game.NetworkGame;
import org.fogofwarlabs.sc4j.engine.net.game.PeerMessage;
import org.fogofwarlabs.sc4j.engine.net.game.PeerMessages;
import org.fogofwarlabs.sc4j.engine.net.lobby.NetworkGameStart;
import org.fogofwarlabs.sc4j.engine.net.lobby.RoomMember;
import org.fogofwarlabs.sc4j.engine.net.lobby.RoomSlot;
import org.fogofwarlabs.sc4j.engine.net.lobby.RoomState;
import org.fogofwarlabs.sc4j.engine.net.room.GameChat;
import org.fogofwarlabs.sc4j.engine.net.room.RoomSession;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.session.GameSession;
import org.fogofwarlabs.sc4j.engine.session.ReplayPlayer;
import org.fogofwarlabs.sc4j.engine.session.SimulationPacer;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.replay.ReplayLibrary;
import org.fogofwarlabs.sc4j.smogfront.rules.TeamOutcomeUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs the started game of a room on a network ({@link RoomSession}) in the lockstep session of the room's network game: the member of this
 * machine plays the slot it took in the room or observes, nobody pauses the game, the chat goes to every machine ({@link GameChat}), and the
 * game is recorded in the run's replay format and saved when it ends or is left.
 * <p>
 * The first update reports this machine as ready; the ticks run once every machine is. A person who is gone, by leaving or by a connection
 * that ended, shows as a notice; the rules defeat the person's side on every machine ({@link PlayerDepartedEvent}). A person who leaves gives
 * up first ({@link #leave}), so that the game is decided on every machine before this machine goes. A state hash that does not match another
 * machine's, and a network that fails, end the run with a failure.
 */
public final class NetworkRun implements GameRun {
    private static final @NotNull Logger LOGGER = Logger.of(NetworkRun.class);

    private static final @NotNull String LOG_LABEL = "GAME";

    /**
     * Cuts a chat line to the most code points a line has ({@link GameChat#MAXIMUM_TEXT_LENGTH}).
     */
    private static @NotNull String cut(@NotNull String text) {
        if (text.codePointCount(0, text.length()) <= GameChat.MAXIMUM_TEXT_LENGTH) {
            return text;
        }

        return text.substring(0, text.offsetByCodePoints(0, GameChat.MAXIMUM_TEXT_LENGTH));
    }


    private final @NotNull SmogfrontClient shared;
    private final @NotNull RoomSession<?> room;
    private final @NotNull GameChat chat;

    private @Nullable Game game;
    private @Nullable GameSession session;
    private @Nullable SimulationPacer pacer;
    private @Nullable Player person;

    private final @NotNull StateHashLog hashes;

    private final @NotNull List<@NotNull Seat> seats;
    private final @NotNull List<@NotNull RunMessage> messages;

    private boolean ready;
    private @Nullable String failure;

    private boolean finished;
    private boolean closed;

    /**
     * Creates a {@link NetworkRun} instance over a room whose game has started; the run closes the room.
     *
     * @param shared the shared services of the game's scenes
     * @param room   the room, whose network game has created this machine's game
     * @throws IllegalStateException if the room's game has not started
     */
    public NetworkRun(@NotNull SmogfrontClient shared, @NotNull RoomSession<?> room) {
        this.shared = shared;
        this.room   = room;
        this.chat   = room.createChat();

        this.game    = null;
        this.session = null;
        this.pacer   = null;
        this.person  = null;

        this.hashes = new StateHashLog(LOG_LABEL);

        this.seats    = new ArrayList<>();
        this.messages = new ArrayList<>();

        this.ready   = false;
        this.failure = null;

        this.finished = false;
        this.closed   = false;

        room.getNetworkGame().addDepartureListener((departure, tick) -> this.noteDeparture(departure));
        room.getNetworkGame().addDesyncListener((mismatch, tick, mismatchCount) -> this.failOutOfSync(tick));
    }

    /**
     * @return the game
     * @throws IllegalStateException if the run is not open
     */
    @Override
    public @NotNull Game getGame() {
        Game current = this.game;

        if (current == null) {
            throw Exceptions.newIllegalStateException("The run is not open.");
        }

        return current;
    }

    /**
     * @return the session of the game
     * @throws IllegalStateException if the run is not open
     */
    @Override
    public @NotNull GameSession getSession() {
        GameSession current = this.session;

        if (current == null) {
            throw Exceptions.newIllegalStateException("The run is not open.");
        }

        return current;
    }

    /**
     * @return the pacer that runs the ticks of the game
     * @throws IllegalStateException if the run is not open
     */
    @Override
    public @NotNull SimulationPacer getPacer() {
        SimulationPacer current = this.pacer;

        if (current == null) {
            throw Exceptions.newIllegalStateException("The run is not open.");
        }

        return current;
    }

    /**
     * @return the player the person at this machine plays, or {@code null} for an observer
     */
    @Override
    public @Nullable Player getPerson() {
        return this.person;
    }

    /**
     * @return the playing sides of the game in slot order, a person under the name of its member of the room
     */
    @Override
    public @NotNull List<@NotNull Seat> getSeats() {
        return List.copyOf(this.seats);
    }

    /**
     * @return {@code null}: the game is played
     */
    @Override
    public @Nullable ReplayPlayer findReplayPlayer() {
        return null;
    }

    /**
     * @return {@code false}: nobody pauses a game other machines run
     */
    @Override
    public boolean isPausable() {
        return false;
    }

    /**
     * @return {@code true}: the machines of the room run the game
     */
    @Override
    public boolean isShared() {
        return true;
    }

    /**
     * Returns whether the game is over for this machine: it is decided, the team of the person at this machine is decided
     * ({@link TeamOutcomeUtils}) or the run failed.
     *
     * @return {@code true} if the game is over for this machine, {@code false} otherwise
     */
    @Override
    public boolean isEnded() {
        Game current = this.game;
        Player local = this.person;

        if (current == null) {
            return false;
        }

        return this.failure != null || current.getOutcome().isGameOver() ||
               local != null && TeamOutcomeUtils.findTeamOutcome(current, local) != PlayerOutcome.PLAYING;
    }

    /**
     * @return the line that says the game went out of sync or the connection was lost, or {@code null} if the run did not fail
     */
    @Override
    public @Nullable String findFailure() {
        return this.failure;
    }

    /**
     * Finds the name of the member that plays a slot of the started room.
     */
    private @Nullable String findSlotName(@NotNull RoomState started, int slotIndex) {
        RoomSlot slot = started.findSlot(slotIndex);
        LockstepPeer peer = slot == null ? null : slot.getMember();
        RoomMember member = peer == null ? null : started.findMember(peer);

        return member == null ? null : member.getName();
    }


    /**
     * Opens the run: creates or takes the game, its session and its pacer, and hands the session to the scene's holder.
     * <p>
     * Takes the game, the session and the pacer of the room's network game, which owns them; the holder only holds the session.
     *
     * @param client the client's shared services
     * @param holder the holder of the scene's session, which measures it
     * @throws IOException if the room's game has not started
     */
    @Override
    public void open(@NotNull SceneClient client, @NotNull SceneSession holder) throws IOException {
        NetworkGame<?> networkGame = this.room.getNetworkGame();
        NetworkGameStart<?> start = networkGame.getStart();
        Game started = networkGame.getGame();
        GameSession startedSession = networkGame.getSession();
        SimulationPacer startedPacer = networkGame.getPacer();

        if (start == null || started == null || startedSession == null || startedPacer == null) {
            throw Exceptions.newIOException("The room's game has not started.");
        }

        holder.openShared(startedSession, startedPacer);
        startedSession.getSimulation().addTickListener(this.hashes);

        this.game    = started;
        this.session = startedSession;
        this.pacer   = startedPacer;
        this.person  = networkGame.getLocalPlayer();

        this.seats.clear();
        this.seats.addAll(Seat.listOf(started, this.shared.getTexts(), slotIndex -> this.findSlotName(start.getRoom(), slotIndex)));
    }

    /**
     * Gives the game's screen what only the run knows, such as the names of the other machines.
     * <p>
     * The screen's waiting dialog names the machines it waits for after their members of the room.
     *
     * @param screen the game's screen
     */
    @Override
    public void equip(@NotNull GameScreen screen) {
        WaitingDialog dialog = screen.getWaitingDialog();

        if (dialog != null) {
            dialog.setPeerNames(this.chat::findName);
        }
    }

    /**
     * Runs the ticks of the game that an elapsed time allows, none once the game is decided.
     * <p>
     * Reports this machine as ready at the first call. Runs the ticks whose turns arrived through the pacer of the network game, none once the
     * run failed, and takes the chat. A decided or failed run still carries out the room's network.
     *
     * @param elapsed the time since the last update in milliseconds
     */
    @Override
    public void update(long elapsed) {
        Game current = this.getGame();

        try {
            if (!this.ready) {
                this.ready = true;

                this.room.reportReady();
            }

            if (this.failure != null || current.getOutcome().isGameOver()) {
                this.room.poll();
            } else {
                this.room.runDueTicks(elapsed);
            }
        } catch (IOException | UncheckedIOException exception) {
            LOGGER.warning("NETWORK GAME FAILED: {0}", exception.getMessage());

            this.failure = this.shared.getTexts().get(GameText.NETWORK_CONNECTION_LOST);
        }

        this.takeChat(current);
    }

    /**
     * Adds the notice of another member that is gone, by leaving or by a connection that ended.
     */
    private void noteDeparture(@NotNull PeerDeparture departure) {
        NetworkGameStart<?> start = this.room.getNetworkGame().getStart();
        GameText notice = departure.getKind() == DepartureKind.LEFT ? GameText.NETWORK_LEFT : GameText.NETWORK_DROPPED;

        if (start == null || departure.getPeer() != start.getLocalPeer()) {
            this.messages.add(new RunMessage(null, null, this.shared.getTexts().format(notice, this.chat.findName(departure.getPeer()))));
        }
    }

    /**
     * Ends the run with the failure of a game whose state hash does not match another machine's, unless it failed before.
     */
    private void failOutOfSync(int tick) {
        if (this.failure == null) {
            LOGGER.warning("NETWORK GAME OUT OF SYNC before tick {0}", Integer.toString(tick));

            this.failure = this.shared.getTexts().get(GameText.NETWORK_OUT_OF_SYNC);
        }
    }

    private void takeChat(@NotNull Game current) {
        PeerMessages<?> network = this.room.getNetworkGame().getMessages();
        NetworkGameStart<?> start = this.room.getNetworkGame().getStart();
        PeerMessage message = network == null ? null : network.receive(GameChat.CHANNEL);

        while (message != null) {
            LockstepPeer sender = message.getSender();
            Player player = start == null ? null : start.findPlayer(current, sender);

            this.messages.add(new RunMessage(this.chat.findName(sender), player, new String(message.getBytes(), StandardCharsets.UTF_8)));

            message = network.receive(GameChat.CHANNEL);
        }
    }

    /**
     * Sends a chat line of the person at this machine to everybody in the game.
     * <p>
     * The person's own line shows as the others read it.
     *
     * @param text the line
     */
    @Override
    public void sendChat(@NotNull String text) {
        NetworkGameStart<?> start = this.room.getNetworkGame().getStart();

        this.chat.send(text);

        if (start != null) {
            this.messages.add(new RunMessage(this.chat.findName(start.getLocalPeer()), this.person, cut(text)));
        }
    }

    /**
     * Takes the chat lines and notices that came since the last call, the person's own lines included, oldest first.
     *
     * @return the lines
     */
    @Override
    public @NotNull List<@NotNull RunMessage> takeMessages() {
        List<RunMessage> taken = List.copyOf(this.messages);

        this.messages.clear();

        return taken;
    }

    /**
     * Makes the person at this machine give up a game that is not decided: the person's side is defeated on every machine. A run without a
     * person or without other machines does nothing.
     * <p>
     * The person's surrender goes into the command stream of the game; the side is defeated when its turn runs.
     */
    @Override
    public void leave() {
        Game current = this.game;
        GameSession running = this.session;
        Player local = this.person;
        CommandSink sink = running == null ? null : running.getCommandSink();

        if (current == null || local == null || sink == null || this.failure != null) {
            return;
        }

        if (!current.getOutcome().isGameOver() && current.getOutcome().getOutcome(local) == PlayerOutcome.PLAYING) {
            sink.submit(local, this.shared.getContent().getCommands().getSurrenderCommand(), SurrenderCommand.INSTANCE);
        }
    }

    /**
     * Ends the run for this machine: saves the replay of a recorded game and writes the game's last state hash to the log. Calling it again
     * does nothing.
     */
    @Override
    public void finish() {
        Game current = this.game;
        GameRecording recorded = this.room.getRecording();

        if (this.finished || current == null) {
            return;
        }

        this.finished = true;

        this.hashes.logEnd(current);

        if (recorded != null) {
            try {
                LOGGER.info("REPLAY SAVED: {0}", new ReplayLibrary(this.shared.getClient().getRun()).save(recorded));
            } catch (IOException exception) {
                LOGGER.warning("REPLAY NOT SAVED: {0}", exception.getMessage());
            }
        }
    }

    /**
     * Closes the run: finishes it ({@link #finish}), leaves a game other machines run and closes the game's session if the run owns it.
     * <p>
     * Leaves the room's game and answers the other machines until they know, for at most {@value NetworkGame#DEPARTURE_MILLIS} milliseconds,
     * then closes the room, which closes the game's session.
     */
    @Override
    public void close() {
        GameSession current = this.session;

        if (this.closed) {
            return;
        }

        this.closed = true;

        this.finish();

        IgnoreException.execute(
                () -> {
                    if (current != null) {
                        current.getSimulation().removeTickListener(this.hashes);
                    }
                },
                this.room.getNetworkGame()::finish,
                this.room::close
        );
    }
}
