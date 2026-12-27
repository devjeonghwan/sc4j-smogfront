package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.fogofwarlabs.sc4j.engine.content.type.SoundType;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.game.system.GameSystem;
import org.fogofwarlabs.sc4j.engine.game.system.SystemKey;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.smogfront.trigger.action.*;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Presents what the triggers of a custom map show to the players: it posts a {@link TriggerPresentedEvent} for each message, sound, ping,
 * camera move and transmission, and keeps what stays on screen: the objectives of each player, the leaderboard, the countdown, the labels of
 * the locations and the next mission.
 * <p>
 * What stays on screen is kept as the action that set it, so it is part of the game's state.
 */
public interface TriggerPresentation extends GameSystem {
    /**
     * The key of the presentation of a game.
     */
    @NotNull SystemKey<TriggerPresentation> KEY = SystemKey.of("smogfront.trigger-presentation", TriggerPresentation.class);

    /**
     * Returns the objectives a player sees.
     *
     * @param player the player
     * @return the action that set the objectives, or {@code null} if the player sees none
     */
    @Nullable ObjectivesAction getObjectives(@NotNull Player player);

    /**
     * Sets the objectives a player sees.
     *
     * @param player     the player
     * @param objectives the action that sets the objectives, a trigger action of the map, or {@code null} to show none
     */
    void setObjectives(@NotNull Player player, @Nullable ObjectivesAction objectives);

    /**
     * @return the action that shows the leaderboard, or {@code null} if no leaderboard shows
     */
    @Nullable LeaderboardAction getLeaderboard();

    /**
     * Shows or hides the leaderboard of every player.
     *
     * @param leaderboard the action that shows the leaderboard, a trigger action of the map, or {@code null} to hide it
     */
    void setLeaderboard(@Nullable LeaderboardAction leaderboard);

    /**
     * @return the action that shows the countdown, or {@code null} if no countdown shows
     */
    @Nullable CountdownAction getCountdown();

    /**
     * Shows or hides the countdown of every player.
     *
     * @param countdown the action that shows the countdown, a trigger action of the map, or {@code null} to hide it
     */
    void setCountdown(@Nullable CountdownAction countdown);

    /**
     * @return the actions that show the labels of the locations, one for each location with a label
     */
    @NotNull List<@NotNull ShowLabelAction> getLabels();

    /**
     * Shows the label of a location in place of the label the location has, or takes the label of the location away.
     *
     * @param label the action, a trigger action of the map; one without text takes the label away
     */
    void setLabel(@NotNull ShowLabelAction label);

    /**
     * @return the action that chose the next mission, or {@code null} if none was chosen
     */
    @Nullable NextMissionAction getNextMission();

    /**
     * Chooses the next mission of a campaign.
     *
     * @param nextMission the action that chooses the next mission, a trigger action of the map, or {@code null} for none
     */
    void setNextMission(@Nullable NextMissionAction nextMission);


    /**
     * Shows a message in the message panel of a player.
     *
     * @param player the player
     * @param text   the text
     */
    void showMessage(@NotNull Player player, @NotNull MapText text);

    /**
     * Plays a sound for a player.
     *
     * @param player the player
     * @param sound  the sound
     */
    void playSound(@NotNull Player player, @NotNull SoundType sound);

    /**
     * Pings a position on the minimap of a player.
     *
     * @param player the player
     * @param x      the x position in world units
     * @param y      the y position in world units
     */
    void pingMinimap(@NotNull Player player, int x, int y);

    /**
     * Centres the camera of a player on a position.
     *
     * @param player the player
     * @param x      the x position in world units
     * @param y      the y position in world units
     */
    void centerView(@NotNull Player player, int x, int y);

    /**
     * Shows a transmission to a player: a picture and a name with a text and a sound, for a time.
     *
     * @param player       the player
     * @param transmission the transmission
     */
    void transmit(@NotNull Player player, @NotNull TransmissionAction transmission);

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
    void showEffect(@Nullable Player player, @NotNull TriggerEffect effect, @Nullable SoundType sound, int x, int y, int width, int height);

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
    void markGround(@Nullable Player player, @NotNull GroundMark mark, @Nullable Player owner, int x, int y, int width, int height, int duration);

    /**
     * Makes units the selection of a player.
     *
     * @param player the player
     * @param units  the units, which are selected in this order
     */
    void selectUnits(@NotNull Player player, @NotNull List<@NotNull Unit> units);
}
