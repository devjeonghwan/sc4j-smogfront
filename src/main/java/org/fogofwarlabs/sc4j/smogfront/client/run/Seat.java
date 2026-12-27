package org.fogofwarlabs.sc4j.smogfront.client.run;

import org.fogofwarlabs.sc4j.engine.file.GameFileSummary;
import org.fogofwarlabs.sc4j.engine.game.ControllerKind;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.game.PlayerSlot;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.trigger.CustomMapUtils;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.CustomMapData;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapPlayer;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/**
 * Holds one playing side of a game as the screens name it: its player, the slot of the player in the game's setup, and the name of the
 * person who plays it or of the computer player, in the current language of the game's texts.
 */
public final class Seat {
    /**
     * Lists the playing sides of a game in slot order. A side the triggers of a custom map play has the name the map gives it, if any.
     *
     * @param game  the game
     * @param texts the game's texts, which name a side without a name after its kind
     * @param names gives the name of the side of a slot index, or {@code null} for a side without one; read each time a name is shown
     * @return the sides
     */
    public static @NotNull List<@NotNull Seat> listOf(@NotNull Game game, @NotNull GameTexts texts, @NotNull IntFunction<@Nullable String> names) {
        List<Seat> seats = new ArrayList<>();
        CustomMapData customMap = CustomMapUtils.findData(game);

        for (PlayerSlot slot : GameFileSummary.findPlayingSlots(game.getSetup().getPlayers())) {
            MapPlayer mapPlayer = customMap != null && customMap.isCustom() ? customMap.findPlayer(slot.getSlotIndex()) : null;
            boolean mapControlled = mapPlayer != null && CustomMapUtils.isMapControlled(mapPlayer, slot);

            seats.add(new Seat(game.getPlayer(slot.getSlotIndex()), slot, texts, names, mapControlled, mapControlled ? mapPlayer.getName() : null));
        }

        return seats;
    }

    /**
     * Finds the side of a player among sides.
     *
     * @param seats  the sides
     * @param player the player
     * @return the side, or {@code null} if none of the sides is the player's
     */
    public static @Nullable Seat find(@NotNull List<@NotNull Seat> seats, @NotNull Player player) {
        for (Seat seat : seats) {
            if (seat.getPlayer() == player) {
                return seat;
            }
        }

        return null;
    }


    private final @NotNull Player player;
    private final @NotNull PlayerSlot slot;

    private final @NotNull GameTexts texts;
    private final @NotNull IntFunction<@Nullable String> names;

    private final boolean mapControlled;
    private final @Nullable MapText mapName;

    /**
     * Creates a {@link Seat} instance.
     *
     * @param player        the player
     * @param slot          the slot of the player in the game's setup
     * @param texts         the game's texts, which name a side without a name after its kind
     * @param names         gives the name of the side of a slot index, or {@code null} for a side without one
     * @param mapControlled {@code true} if the triggers of a custom map play the side, {@code false} otherwise
     * @param mapName       the name the custom map gives such a side, or {@code null} for none
     */
    private Seat(@NotNull Player player, @NotNull PlayerSlot slot, @NotNull GameTexts texts, @NotNull IntFunction<@Nullable String> names,
                 boolean mapControlled, @Nullable MapText mapName) {
        this.player = player;
        this.slot   = slot;

        this.texts = texts;
        this.names = names;

        this.mapControlled = mapControlled;
        this.mapName       = mapName;
    }

    /**
     * @return the player
     */
    public @NotNull Player getPlayer() {
        return this.player;
    }

    /**
     * @return the slot of the player in the game's setup
     */
    public @NotNull PlayerSlot getSlot() {
        return this.slot;
    }

    /**
     * @return {@code true} if the triggers of a custom map play the side, {@code false} otherwise
     */
    public boolean isMapControlled() {
        return this.mapControlled;
    }

    /**
     * @return the name of the person who plays the side, or of the computer player, in the current language
     */
    public @NotNull String getName() {
        if (this.mapName != null) {
            return this.mapName.get(this.texts.getLanguage().getTag());
        }

        int slotIndex = this.slot.getSlotIndex();
        String given = this.names.apply(slotIndex);

        if (given != null) {
            return given;
        }

        return this.isPerson() ? this.texts.format(GameText.SEAT_PLAYER, slotIndex + 1) : this.texts.get(GameText.SEAT_COMPUTER);
    }

    /**
     * @return {@code true} if a person plays the side, {@code false} if a computer player does
     */
    public boolean isPerson() {
        return this.slot.getControllerKind() == ControllerKind.HUMAN;
    }
}
