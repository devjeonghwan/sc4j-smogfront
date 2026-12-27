package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.fogofwarlabs.sc4j.engine.content.type.SoundType;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.event.EventChannel;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.map.WorldRegion;
import org.fogofwarlabs.sc4j.engine.map.format.json.StandardMapData;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.state.StateHash;
import org.fogofwarlabs.sc4j.engine.state.StateHashContributor;
import org.fogofwarlabs.sc4j.engine.state.StateScope;
import org.fogofwarlabs.sc4j.engine.state.snapshot.SnapshotContributor;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotReader;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotWriter;
import org.fogofwarlabs.sc4j.engine.trigger.Trigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerRecords;
import org.fogofwarlabs.sc4j.smogfront.trigger.action.*;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Posts the presentation of a custom map's triggers as {@link TriggerPresentedEvent}s and keeps what stays on screen as the position of the
 * action that set it among the actions of the map's triggers, in trigger order. The state has one cell for the leaderboard, the countdown and
 * the next mission each, one for the objectives of each player and one for each location a trigger of the map labels.
 * <p>
 * In a game whose map is not a custom map the system posts nothing, keeps nothing and adds nothing to the state hash or snapshot. What stays
 * on screen is part of the game's state hash and snapshot.
 */
public final class StandardTriggerPresentation implements TriggerPresentation, StateHashContributor, SnapshotContributor {
    private static final int NONE = -1;

    private static final int LEADERBOARD = 0;
    private static final int COUNTDOWN = 1;
    private static final int NEXT_MISSION = 2;
    private static final int FIRST_OBJECTIVES = 3;

    private @NotNull List<@NotNull TriggerAction> actions;
    private @NotNull List<@NotNull WorldRegion> labelRegions;
    private @Nullable EventChannel<TriggerPresentedEvent> channel;

    private int @NotNull [] state;
    private long revision;

    /**
     * Creates a {@link StandardTriggerPresentation} instance that presents nothing until it is attached.
     */
    public StandardTriggerPresentation() {
        this.actions      = List.of();
        this.labelRegions = List.of();
        this.channel      = null;

        this.state    = new int[0];
        this.revision = 0;
    }

    /**
     * Resolves what this system uses from the game. Called once, after every system exists.
     * <p>
     * In a game of a custom map, lists the actions of the map's triggers and registers its state.
     *
     * @param game the game
     */
    @Override
    public void attach(@NotNull Game game) {
        StandardMapData mapData = CustomMapUtils.findData(game) != null ? game.getMap().find(StandardMapData.KEY) : null;

        if (mapData == null) {
            return;
        }

        List<TriggerAction> listed = new ArrayList<>();
        List<WorldRegion> labelled = new ArrayList<>();

        for (Trigger trigger : mapData.getTriggers()) {
            TriggerRecords records = trigger.getRecords();

            for (int index = 0; index < records.getActionCount(); index++) {
                TriggerAction action = records.getAction(index);

                listed.add(action);

                if (action instanceof ShowLabelAction label && !labelled.contains(label.getRegion())) {
                    labelled.add(label.getRegion());
                }
            }
        }

        this.actions      = listed;
        this.labelRegions = labelled;
        this.channel      = game.getEvents().getChannel(TriggerPresentedEvent.TYPE);

        this.state = new int[FIRST_OBJECTIVES + game.getPlayerCount() + labelled.size()];

        Arrays.fill(this.state, NONE);
        game.addStateContributor(KEY.getName(), this, StateScope.SHARED);
    }


    /**
     * Returns the objectives a player sees.
     *
     * @param player the player
     * @return the action that set the objectives, or {@code null} if the player sees none
     */
    @Override
    public @Nullable ObjectivesAction getObjectives(@NotNull Player player) {
        int cell = FIRST_OBJECTIVES + player.getIndex();

        return cell < this.state.length - this.labelRegions.size() ? this.find(ObjectivesAction.class, this.state[cell]) : null;
    }

    /**
     * Sets the objectives a player sees.
     *
     * @param player     the player
     * @param objectives the action that sets the objectives, a trigger action of the map, or {@code null} to show none
     */
    @Override
    public void setObjectives(@NotNull Player player, @Nullable ObjectivesAction objectives) {
        int cell = FIRST_OBJECTIVES + player.getIndex();

        if (cell < this.state.length - this.labelRegions.size()) {
            this.state[cell] = this.indexOf(objectives);
            this.revision++;
            this.post(TriggerPresentedEvent.Kind.OBJECTIVES, player, objectives != null ? objectives.getText() : null, null, null, 0, 0, 0);
        }
    }

    /**
     * @return the action that shows the leaderboard, or {@code null} if no leaderboard shows
     */
    @Override
    public @Nullable LeaderboardAction getLeaderboard() {
        return this.state.length > LEADERBOARD ? this.find(LeaderboardAction.class, this.state[LEADERBOARD]) : null;
    }

    /**
     * Shows or hides the leaderboard of every player.
     *
     * @param leaderboard the action that shows the leaderboard, a trigger action of the map, or {@code null} to hide it
     */
    @Override
    public void setLeaderboard(@Nullable LeaderboardAction leaderboard) {
        if (this.state.length > LEADERBOARD) {
            this.state[LEADERBOARD] = this.indexOf(leaderboard);
            this.revision++;
            this.post(TriggerPresentedEvent.Kind.LEADERBOARD, null, leaderboard != null ? leaderboard.getTitle() : null, null, null, 0, 0, 0);
        }
    }

    /**
     * @return the action that shows the countdown, or {@code null} if no countdown shows
     */
    @Override
    public @Nullable CountdownAction getCountdown() {
        return this.state.length > COUNTDOWN ? this.find(CountdownAction.class, this.state[COUNTDOWN]) : null;
    }

    /**
     * Shows or hides the countdown of every player.
     *
     * @param countdown the action that shows the countdown, a trigger action of the map, or {@code null} to hide it
     */
    @Override
    public void setCountdown(@Nullable CountdownAction countdown) {
        if (this.state.length > COUNTDOWN) {
            this.state[COUNTDOWN] = this.indexOf(countdown);
            this.revision++;
            this.post(TriggerPresentedEvent.Kind.COUNTDOWN, null, countdown != null ? countdown.getLabel() : null, null, null, 0, 0, 0);
        }
    }

    /**
     * @return the actions that show the labels of the locations, one for each location with a label
     */
    @Override
    public @NotNull List<@NotNull ShowLabelAction> getLabels() {
        List<ShowLabelAction> labels = new ArrayList<>(this.labelRegions.size());

        for (int cell = this.state.length - this.labelRegions.size(); cell < this.state.length; cell++) {
            ShowLabelAction label = this.find(ShowLabelAction.class, this.state[cell]);

            if (label != null) {
                labels.add(label);
            }
        }

        return labels;
    }

    /**
     * Shows the label of a location in place of the label the location has, or takes the label of the location away.
     *
     * @param label the action, a trigger action of the map; one without text takes the label away
     */
    @Override
    public void setLabel(@NotNull ShowLabelAction label) {
        int position = this.labelRegions.indexOf(label.getRegion());

        if (position >= 0) {
            this.state[this.state.length - this.labelRegions.size() + position] = label.getText() != null ? this.indexOf(label) : NONE;
            this.revision++;
        }
    }

    /**
     * @return the action that chose the next mission, or {@code null} if none was chosen
     */
    @Override
    public @Nullable NextMissionAction getNextMission() {
        return this.state.length > NEXT_MISSION ? this.find(NextMissionAction.class, this.state[NEXT_MISSION]) : null;
    }

    /**
     * Chooses the next mission of a campaign.
     *
     * @param nextMission the action that chooses the next mission, a trigger action of the map, or {@code null} for none
     */
    @Override
    public void setNextMission(@Nullable NextMissionAction nextMission) {
        if (this.state.length > NEXT_MISSION) {
            this.state[NEXT_MISSION] = this.indexOf(nextMission);
            this.revision++;
        }
    }


    /**
     * Shows a message in the message panel of a player.
     *
     * @param player the player
     * @param text   the text
     */
    @Override
    public void showMessage(@NotNull Player player, @NotNull MapText text) {
        this.post(TriggerPresentedEvent.Kind.MESSAGE, player, text, null, null, 0, 0, 0);
    }

    /**
     * Plays a sound for a player.
     *
     * @param player the player
     * @param sound  the sound
     */
    @Override
    public void playSound(@NotNull Player player, @NotNull SoundType sound) {
        this.post(TriggerPresentedEvent.Kind.SOUND, player, null, null, sound, 0, 0, 0);
    }

    /**
     * Pings a position on the minimap of a player.
     *
     * @param player the player
     * @param x      the x position in world units
     * @param y      the y position in world units
     */
    @Override
    public void pingMinimap(@NotNull Player player, int x, int y) {
        this.post(TriggerPresentedEvent.Kind.PING, player, null, null, null, x, y, 0);
    }

    /**
     * Centres the camera of a player on a position.
     *
     * @param player the player
     * @param x      the x position in world units
     * @param y      the y position in world units
     */
    @Override
    public void centerView(@NotNull Player player, int x, int y) {
        this.post(TriggerPresentedEvent.Kind.CAMERA, player, null, null, null, x, y, 0);
    }

    /**
     * Shows a transmission to a player: a picture and a name with a text and a sound, for a time.
     *
     * @param player       the player
     * @param transmission the transmission
     */
    @Override
    public void transmit(@NotNull Player player, @NotNull TransmissionAction transmission) {
        TriggerPresentedEvent event = this.prepare(TriggerPresentedEvent.Kind.TRANSMISSION, player,
                                                   transmission.getText(), transmission.getPortrait(), transmission.getSound(),
                                                   0, 0, transmission.getDuration());

        if (event != null) {
            event.setSpeaker(transmission.getSpeaker(), transmission.getPicture());
            this.publish(event);
        }
    }

    /**
     * Shows an effect over an area, more than once over a large one, with a sound that is heard near its centre.
     *
     * @param player the player, or {@code null} for every player
     * @param effect the effect
     * @param sound  the sound, or {@code null} for none
     * @param x      the x position of the centre of the area in world units
     * @param y      the y position of the centre of the area in world units
     * @param width  the width of the area in world units
     * @param height the height of the area in world units
     */
    @Override
    public void showEffect(@Nullable Player player, @NotNull TriggerEffect effect, @Nullable SoundType sound, int x, int y, int width, int height) {
        TriggerPresentedEvent event = this.prepare(TriggerPresentedEvent.Kind.EFFECT, player, null, null, sound, x, y, 0);

        if (event != null) {
            event.setEffect(effect);
            event.setSize(width, height);
            this.publish(event);
        }
    }

    /**
     * Marks the ground of an area for a time.
     *
     * @param player   the player, or {@code null} for every player
     * @param mark     the mark
     * @param owner    the player the area belongs to, in whose colour a {@link GroundMark#HELD} mark shows, or {@code null} for none
     * @param x        the x position of the centre of the area in world units
     * @param y        the y position of the centre of the area in world units
     * @param width    the width of the area in world units
     * @param height   the height of the area in world units
     * @param duration the time the mark shows, in ticks
     */
    @Override
    public void markGround(@Nullable Player player, @NotNull GroundMark mark, @Nullable Player owner,
                           int x, int y, int width, int height, int duration) {
        TriggerPresentedEvent event = this.prepare(TriggerPresentedEvent.Kind.MARK, player, null, null, null, x, y, duration);

        if (event != null) {
            event.setMark(mark, owner);
            event.setSize(width, height);
            this.publish(event);
        }
    }

    /**
     * Makes units the selection of a player.
     *
     * @param player the player
     * @param units  the units, which are selected in this order
     */
    @Override
    public void selectUnits(@NotNull Player player, @NotNull List<@NotNull Unit> units) {
        TriggerPresentedEvent event = this.prepare(TriggerPresentedEvent.Kind.SELECTION, player, null, null, null, 0, 0, 0);

        if (event != null) {
            event.setUnits(units);
            this.publish(event);
        }
    }

    /**
     * Mixes this part of the simulation state into the hash: what stays on screen.
     *
     * @param hash  the hash being computed
     * @param scope the scope of the pass, {@link StateScope#SHARED} for the shared state hash or {@link StateScope#MACHINE} for the full one
     */
    @Override
    public void contributeStateHash(@NotNull StateHash hash, @NotNull StateScope scope) {
        hash.mixArray(this.state);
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
     * Writes this part of the simulation state: what stays on screen.
     *
     * @param writer the writer of the snapshot
     */
    @Override
    public void writeSnapshot(@NotNull StateSnapshotWriter writer) {
        writer.writeInts(this.state);
    }

    /**
     * Reads this part of the simulation state back, replacing the current values.
     *
     * @param reader the reader of the snapshot
     * @throws IOException if the snapshot ends early or does not fit the players of the game
     */
    @Override
    public void readSnapshot(@NotNull StateSnapshotReader reader) throws IOException {
        reader.readInts(this.state);

        this.revision++;
    }

    private int indexOf(@Nullable TriggerAction action) {
        for (int index = 0; action != null && index < this.actions.size(); index++) {
            if (this.actions.get(index) == action) {
                return index;
            }
        }

        return NONE;
    }

    private <A extends TriggerAction> @Nullable A find(@NotNull Class<A> type, int index) {
        TriggerAction action = index >= 0 && index < this.actions.size() ? this.actions.get(index) : null;

        return type.isInstance(action) ? type.cast(action) : null;
    }

    private void post(@NotNull TriggerPresentedEvent.Kind kind, @Nullable Player player,
                      @Nullable MapText text, @Nullable UnitType portrait, @Nullable SoundType sound,
                      int x, int y, int duration) {
        TriggerPresentedEvent event = this.prepare(kind, player, text, portrait, sound, x, y, duration);

        if (event != null) {
            this.publish(event);
        }
    }

    private @Nullable TriggerPresentedEvent prepare(@NotNull TriggerPresentedEvent.Kind kind, @Nullable Player player,
                                                    @Nullable MapText text, @Nullable UnitType portrait, @Nullable SoundType sound,
                                                    int x, int y, int duration) {
        EventChannel<TriggerPresentedEvent> attachedChannel = this.channel;

        if (attachedChannel == null || !attachedChannel.isListened()) {
            return null;
        }

        TriggerPresentedEvent event = attachedChannel.prepare();

        event.set(kind, player, text, portrait, sound);
        event.setPosition(x, y);
        event.setDuration(duration);

        return event;
    }

    private void publish(@NotNull TriggerPresentedEvent event) {
        EventChannel<TriggerPresentedEvent> attachedChannel = this.channel;

        if (attachedChannel != null) {
            attachedChannel.publish(event);
        }
    }
}
