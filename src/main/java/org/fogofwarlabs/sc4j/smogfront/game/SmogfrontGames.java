package org.fogofwarlabs.sc4j.smogfront.game;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.content.type.Faction;
import org.fogofwarlabs.sc4j.engine.game.*;
import org.fogofwarlabs.sc4j.smogfront.computer.ComputerLevel;
import org.fogofwarlabs.sc4j.smogfront.computer.ComputerLevelUtils;
import org.fogofwarlabs.sc4j.smogfront.computer.GameDifficultyUtils;
import org.fogofwarlabs.sc4j.smogfront.content.SmogfrontContent;
import org.fogofwarlabs.sc4j.smogfront.map.SmogfrontMaps;
import org.fogofwarlabs.sc4j.smogfront.trigger.CarriedValues;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Creates the setups of Smogfront games and the games of the run's game definition.
 * <p>
 * A skirmish has the person at this machine in the slot {@value #PERSON_SLOT} and computer players in slots of other start locations of the
 * map, each with the team, the faction and the colour the game setup chose, and the map's neutral slots.
 */
public final class SmogfrontGames {
    /**
     * The player slot of the person at this machine.
     */
    public static final int PERSON_SLOT = 0;
    /**
     * The player slot of the opponent.
     */
    public static final int OPPONENT_SLOT = 1;

    /**
     * The options a game setup may set, in the order of their wire form.
     */
    public static final @NotNull List<@NotNull GameOption<?>> SETUP_OPTIONS = List.of(ComputerLevelUtils.OPTION, GameDifficultyUtils.OPTION,
                                                                                      CarriedValues.OPTION);

    private final @NotNull GameDefinition definition;

    private final @NotNull SmogfrontContent content;
    private final @NotNull SmogfrontMaps maps;

    /**
     * Creates a {@link SmogfrontGames} instance.
     *
     * @param definition the game definition of the run
     * @param content    the game's content
     * @param maps       the game's maps
     */
    public SmogfrontGames(@NotNull GameDefinition definition, @NotNull SmogfrontContent content, @NotNull SmogfrontMaps maps) {
        this.definition = definition;

        this.content = content;
        this.maps    = maps;
    }

    /**
     * @return the factions a player of a skirmish chooses from: Seren, Faber and Caligo
     */
    public @NotNull List<@NotNull Faction> getPlayableFactions() {
        return List.of(this.content.getSeren(), this.content.getFaber(), this.content.getCaligo());
    }

    /**
     * @return the factions a computer player plays: Seren, Faber and Caligo
     */
    public @NotNull List<@NotNull Faction> getComputerFactions() {
        return List.of(this.content.getSeren(), this.content.getFaber(), this.content.getCaligo());
    }

    /**
     * Creates the setup of a skirmish: the person at this machine in the slot {@value #PERSON_SLOT} and the computer players, each in the slot
     * of a start location of the map with its team, colour and faction, the levels of the computer players, and a neutral player for every
     * neutral slot of the map, without a team and with the slot index as its colour.
     *
     * @param map            the map reference, one of the game's maps
     * @param players        the person and the computer players
     * @param computerLevels the levels of the computer players, as {@link ComputerLevelUtils#setLevel} packs them by slot
     * @param seed           the seed of the game's random generator
     * @return the created {@link GameSetup} instance
     * @throws IllegalArgumentException if the game has no such map or no person plays the slot {@value #PERSON_SLOT}
     */
    public @NotNull GameSetup createSkirmishSetup(@NotNull MapReference map, @NotNull List<@NotNull PlayerSlot> players,
                                                  int computerLevels, long seed) {
        for (PlayerSlot player : players) {
            if (player.getSlotIndex() == PERSON_SLOT && player.getControllerKind() == ControllerKind.HUMAN) {
                return this.createRoomSetup(map, players, computerLevels, seed);
            }
        }

        throw Exceptions.newIllegalArgumentException("No person plays the slot {0} of the skirmish.", PERSON_SLOT);
    }

    /**
     * Creates the setup of a game of two computer players on a two-player map: Seren in the slot {@value #PERSON_SLOT}, Faber in the slot
     * {@value #OPPONENT_SLOT}, and a neutral player for every neutral slot of the map.
     *
     * @param map  the map reference, one of the game's maps
     * @param seed the seed of the game's random generator
     * @return the created {@link GameSetup} instance
     * @throws IllegalArgumentException if the game has no such map
     */
    public @NotNull GameSetup createComputerSetup(@NotNull MapReference map, long seed) {
        GameSetup.Builder builder = new GameSetup.Builder(map)
                .addPlayer(new PlayerSlot(PERSON_SLOT, ControllerKind.COMPUTER, Team.NONE, PERSON_SLOT, this.content.getSeren()))
                .addPlayer(new PlayerSlot(OPPONENT_SLOT, ControllerKind.COMPUTER, Team.NONE, OPPONENT_SLOT, this.content.getFaber()));

        return this.addNeutralSlots(builder, map).setSeed(seed).build();
    }

    /**
     * Creates the setup of a room's game: the players of the room's played slots as given, and a neutral player for every neutral slot of the
     * map, without a team and with the slot index as its colour.
     *
     * @param map     the map reference, one of the game's maps
     * @param players the players of the played slots, each with its controller, team, colour and faction
     * @param seed    the seed of the game's random generator
     * @return the created {@link GameSetup} instance
     * @throws IllegalArgumentException if the game has no such map
     */
    public @NotNull GameSetup createRoomSetup(@NotNull MapReference map, @NotNull List<@NotNull PlayerSlot> players, long seed) {
        return this.createSetup(map, players, GameOptions.DEFAULTS, seed);
    }

    /**
     * Creates the setup of a room's game like {@link #createRoomSetup(MapReference, List, long)}, with the levels of the computer players.
     * A setup whose computer players all play at {@link ComputerLevel#NORMAL} carries no option for the levels.
     *
     * @param map            the map reference, one of the game's maps
     * @param players        the players of the played slots, each with its controller, team, colour and faction
     * @param computerLevels the levels of the computer players, as {@link ComputerLevelUtils#setLevel} packs them by slot
     * @param seed           the seed of the game's random generator
     * @return the created {@link GameSetup} instance
     * @throws IllegalArgumentException if the game has no such map
     */
    public @NotNull GameSetup createRoomSetup(@NotNull MapReference map, @NotNull List<@NotNull PlayerSlot> players,
                                              int computerLevels, long seed) {
        GameOptions.Builder options = new GameOptions.Builder();

        if (computerLevels != ComputerLevelUtils.DEFAULT) {
            options.set(ComputerLevelUtils.OPTION, computerLevels);
        }

        return this.createSetup(map, players, options.build(), seed);
    }

    /**
     * Creates the setup of a mission: the players of the played slots, every computer player at the level of the difficulty, the difficulty for
     * the triggers of the map ({@link GameDifficultyUtils}), and the values earlier missions carry on ({@link CarriedValues}).
     *
     * @param map        the map reference, one of the game's maps
     * @param players    the players of the played slots, each with its controller, team, colour and faction
     * @param difficulty the difficulty of the mission
     * @param carried    the values the mission starts with
     * @param seed       the seed of the game's random generator
     * @return the created {@link GameSetup} instance
     * @throws IllegalArgumentException if the game has no such map
     */
    public @NotNull GameSetup createMissionSetup(@NotNull MapReference map, @NotNull List<@NotNull PlayerSlot> players,
                                                 @NotNull ComputerLevel difficulty, @NotNull CarriedValues carried, long seed) {
        GameOptions.Builder options = new GameOptions.Builder().set(GameDifficultyUtils.OPTION, difficulty.getCode());
        int levels = ComputerLevelUtils.DEFAULT;

        for (PlayerSlot player : players) {
            if (player.getControllerKind() == ControllerKind.COMPUTER) {
                levels = ComputerLevelUtils.setLevel(levels, player.getSlotIndex(), difficulty);
            }
        }

        options.set(ComputerLevelUtils.OPTION, levels);
        carried.addTo(options);

        return this.createSetup(map, players, options.build(), seed);
    }

    private @NotNull GameSetup createSetup(@NotNull MapReference map, @NotNull List<@NotNull PlayerSlot> players,
                                           @NotNull GameOptions options, long seed) {
        GameSetup.Builder builder = new GameSetup.Builder(map).setOptions(options);

        for (PlayerSlot player : players) {
            builder.addPlayer(player);
        }

        return this.addNeutralSlots(builder, map).setSeed(seed).build();
    }

    /**
     * Creates a game of a setup in its start state, ready for its first tick.
     *
     * @param setup the setup, whose map is one of the game's maps
     * @return the created {@link Game} instance
     * @throws IllegalArgumentException if the game has no map of the setup
     */
    public @NotNull Game createGame(@NotNull GameSetup setup) {
        return Game.create(this.definition, setup);
    }

    private @NotNull GameSetup.Builder addNeutralSlots(@NotNull GameSetup.Builder builder, @NotNull MapReference map) {
        for (int slotIndex : this.maps.getCatalog().require(map).getNeutralSlots()) {
            builder.addPlayer(new PlayerSlot(slotIndex, ControllerKind.NEUTRAL, Team.NONE, slotIndex, null));
        }

        return builder;
    }
}
