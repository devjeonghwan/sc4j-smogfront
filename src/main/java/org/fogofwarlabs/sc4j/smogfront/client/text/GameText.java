package org.fogofwarlabs.sc4j.smogfront.client.text;

import org.fogofwarlabs.sc4j.base.text.TranslatedText;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * Names the texts of the game's screens by their key in the game's translation table ({@link GameTexts}): {@code smogfront/text/texts.properties}
 * in English and one file per other language. A text with {@code {0}}, {@code {1}}, ... placeholders takes values through
 * {@link GameTexts#format}.
 */
public enum GameText implements TranslatedText {
    /**
     * The refusal of a unit that needs a free device: {@code Needs a free {0}}, the device's name.
     */
    REFUSAL_NEEDS_FREE,
    /**
     * The refusal of a device an enemy holds.
     */
    REFUSAL_HELD,
    /**
     * The refusal of a repair of a unit with all its hit points.
     */
    REFUSAL_NOT_DAMAGED,
    /**
     * The refusal of a module swap without a station near the unit.
     */
    REFUSAL_NO_STATION,
    /**
     * The refusal of a module that is not researched.
     */
    REFUSAL_NOT_RESEARCHED,
    /**
     * The refusal of a drop-off site too near the resources.
     */
    REFUSAL_NEAR_RESOURCES,
    /**
     * The refusal of a condenser site without smog.
     */
    REFUSAL_NEEDS_SMOG,
    /**
     * The refusal of a condenser site near another condenser.
     */
    REFUSAL_CONDENSER_NEAR,

    /**
     * The state of a running device.
     */
    DEVICE_RUNNING,
    /**
     * The state of a running device the person's unit holds: {@code {0}}, the holder's name.
     */
    DEVICE_RUNNING_OWN,
    /**
     * The state of a running device an ally's unit holds: {@code {0}}, the holder's name.
     */
    DEVICE_RUNNING_ALLIED,
    /**
     * The state of a running device an enemy's unit holds: {@code {0}}, the holder's name.
     */
    DEVICE_RUNNING_ENEMY,
    /**
     * The state of a stopped device.
     */
    DEVICE_STOPPED,
    /**
     * The state of an open smog outlet.
     */
    DEVICE_OPEN,
    /**
     * The state of a capped smog outlet.
     */
    DEVICE_CAPPED,
    /**
     * The state of a holder without income.
     */
    DEVICE_NO_INCOME,
    /**
     * The income of a holder: {@code {0}} the amount a second, {@code {1}} the resource's name.
     */
    DEVICE_INCOME,
    /**
     * The time until a stopped device restarts: {@code {0}} seconds.
     */
    DEVICE_RESTARTS,

    /**
     * The notice after the name of a defeated side.
     */
    NOTICE_DEFEATED,
    /**
     * The name of an allied side in a notice: {@code {0}}, the side's name.
     */
    NOTICE_ALLY,
    /**
     * The notice of a building vehicle whose site is taken.
     */
    NOTICE_SITE_TAKEN,
    /**
     * The notice of a building vehicle that may not deploy at its site.
     */
    NOTICE_SITE_REFUSED,
    /**
     * The notice of a building vehicle without a way to its site.
     */
    NOTICE_NO_WAY,
    /**
     * The notice of a drop-off site too near the resources.
     */
    NOTICE_NEAR_RESOURCES,

    /**
     * The name of the first side colour.
     */
    COLOR_BLUE,
    /**
     * The name of the second side colour.
     */
    COLOR_RED,
    /**
     * The name of the third side colour.
     */
    COLOR_GREEN,
    /**
     * The name of the fourth side colour.
     */
    COLOR_YELLOW,
    /**
     * The name of the fifth side colour.
     */
    COLOR_PURPLE,
    /**
     * The name of the sixth side colour.
     */
    COLOR_CYAN,
    /**
     * The name of the seventh side colour.
     */
    COLOR_ORANGE,
    /**
     * The name of the eighth side colour.
     */
    COLOR_GREY,

    /**
     * The syntax of the amount of a cheat command.
     */
    CHEAT_AMOUNT_SYNTAX,
    /**
     * The refusal of a cheat command without a valid amount.
     */
    CHEAT_AMOUNT_REFUSAL,
    /**
     * The summary of the alloy cheat.
     */
    CHEAT_ALLOY,
    /**
     * The reply of the alloy cheat.
     */
    CHEAT_ALLOY_DONE,
    /**
     * The summary of the condensate cheat.
     */
    CHEAT_CONDENSATE,
    /**
     * The reply of the condensate cheat.
     */
    CHEAT_CONDENSATE_DONE,
    /**
     * The summary of the reveal cheat.
     */
    CHEAT_REVEAL,
    /**
     * The reply of the reveal cheat switched on.
     */
    CHEAT_REVEAL_ON,
    /**
     * The reply of the reveal cheat switched off.
     */
    CHEAT_REVEAL_OFF,
    /**
     * The summary of the fast cheat.
     */
    CHEAT_FAST,
    /**
     * The reply of the fast cheat switched on.
     */
    CHEAT_FAST_ON,
    /**
     * The reply of the fast cheat switched off.
     */
    CHEAT_FAST_OFF,
    /**
     * The summary of the supply cheat.
     */
    CHEAT_SUPPLY,
    /**
     * The reply of the supply cheat switched on.
     */
    CHEAT_SUPPLY_ON,
    /**
     * The reply of the supply cheat switched off.
     */
    CHEAT_SUPPLY_OFF,
    /**
     * The summary of the win cheat.
     */
    CHEAT_WIN,
    /**
     * The reply of the win cheat.
     */
    CHEAT_WIN_DONE,
    /**
     * The summary of the lose cheat.
     */
    CHEAT_LOSE,
    /**
     * The reply of the lose cheat.
     */
    CHEAT_LOSE_DONE,
    /**
     * The refusal of a cheat in a game with more than one person.
     */
    CHEAT_REFUSED,

    /**
     * The tooltip of the idle worker button.
     */
    IDLE_WORKERS,
    /**
     * The name of a required camp of a level: {@code any level-{0} camp}.
     */
    REQUIREMENT_CAMP_LEVEL,

    /**
     * The message of an attack on the person's units.
     */
    ALERT_UNDER_ATTACK,
    /**
     * The message of a finished research.
     */
    ALERT_RESEARCH_COMPLETE,
    /**
     * The message of a finished building: {@code {0} complete}, the building's name.
     */
    ALERT_BUILDING_COMPLETE,
    /**
     * The message of a finished unit: {@code {0} ready}, the unit's name.
     */
    ALERT_UNIT_READY,

    /**
     * The label of the button that opens what a worker builds.
     */
    CARD_BUILD,
    /**
     * The tooltip line of the build button.
     */
    CARD_BUILD_TIP,
    /**
     * The label of the button that opens the advanced buildings.
     */
    CARD_ADVANCED,
    /**
     * The tooltip line of the advanced button.
     */
    CARD_ADVANCED_TIP,
    /**
     * The label of the rally button.
     */
    CARD_RALLY,
    /**
     * The tooltip line of the rally button.
     */
    CARD_RALLY_TIP,
    /**
     * The label of the cancel button.
     */
    CARD_CANCEL,
    /**
     * The tooltip line of the cancel button.
     */
    CARD_CANCEL_TIP,
    /**
     * The label of the button that closes a page.
     */
    CARD_BACK,
    /**
     * The tooltip line of the back button.
     */
    CARD_BACK_TIP,

    /**
     * The text of a running order with its target: {@code {0}} the order text, {@code {1}} the target name.
     */
    ORDER_WITH_TARGET,
    /**
     * The text of a running move order.
     */
    ORDER_MOVING,
    /**
     * The text of a running attack order.
     */
    ORDER_ATTACKING,
    /**
     * The text of a running attack move order.
     */
    ORDER_ADVANCING,
    /**
     * The text of a running patrol order.
     */
    ORDER_PATROLLING,
    /**
     * The text of a running hold order.
     */
    ORDER_HOLDING,
    /**
     * The text of a running gather order.
     */
    ORDER_GATHERING,
    /**
     * The text of a running return order.
     */
    ORDER_RETURNING,
    /**
     * The text of a running build order.
     */
    ORDER_BUILDING,

    /**
     * The banner of a won game.
     */
    OUTCOME_VICTORY,
    /**
     * The banner of a lost game.
     */
    OUTCOME_DEFEAT,
    /**
     * The banner of a drawn game.
     */
    OUTCOME_DRAW,
    /**
     * The mark of a player who lost all its buildings while its team played on.
     */
    OUTCOME_KNOCKED_OUT,

    /**
     * The label of the interface volume setting.
     */
    SETTING_INTERFACE_VOLUME,
    /**
     * The label of the ambience volume setting.
     */
    SETTING_AMBIENCE_VOLUME,
    /**
     * The label of the language setting.
     */
    SETTING_LANGUAGE,
    /**
     * The label of the player name setting.
     */
    SETTING_PLAYER_NAME,
    /**
     * The label of the launch option that names the campaign file.
     */
    SETTING_CAMPAIGN,
    /**
     * The label of the stored skirmish map.
     */
    SETTING_SKIRMISH_MAP,
    /**
     * The label of the stored skirmish faction.
     */
    SETTING_SKIRMISH_FACTION,
    /**
     * The label of the stored skirmish colour.
     */
    SETTING_SKIRMISH_COLOR,
    /**
     * The label of the stored skirmish opponents.
     */
    SETTING_SKIRMISH_OPPONENTS,
    /**
     * The label of the stored skirmish teams.
     */
    SETTING_SKIRMISH_TEAMS,

    /**
     * The title of the options.
     */
    OPTIONS_TITLE,
    /**
     * The tab of the sound options.
     */
    OPTIONS_SOUND,
    /**
     * The tab of the game options.
     */
    OPTIONS_GAME,
    /**
     * The tab of the display options.
     */
    OPTIONS_DISPLAY,
    /**
     * The caption of the sound volume.
     */
    OPTIONS_SOUND_VOLUME,
    /**
     * The caption of the music volume.
     */
    OPTIONS_MUSIC_VOLUME,
    /**
     * The caption of the interface volume.
     */
    OPTIONS_INTERFACE_VOLUME,
    /**
     * The caption of the ambience volume.
     */
    OPTIONS_AMBIENCE_VOLUME,
    /**
     * The caption of the scroll speed.
     */
    OPTIONS_SCROLL_SPEED,
    /**
     * The caption of the language.
     */
    OPTIONS_LANGUAGE,
    /**
     * The caption of the interface size.
     */
    OPTIONS_INTERFACE_SIZE,
    /**
     * The caption of the window mode.
     */
    OPTIONS_WINDOW_MODE,
    /**
     * The caption of the vertical sync.
     */
    OPTIONS_VSYNC,
    /**
     * The window mode of a window.
     */
    OPTIONS_WINDOWED,
    /**
     * The window mode of a borderless window.
     */
    OPTIONS_BORDERLESS,
    /**
     * The window mode of the full screen.
     */
    OPTIONS_FULL_SCREEN,
    /**
     * The choice that turns something off.
     */
    OPTIONS_OFF,
    /**
     * The choice that turns something on.
     */
    OPTIONS_ON,
    /**
     * The adaptive vertical sync.
     */
    OPTIONS_ADAPTIVE,
    /**
     * The button that applies the options.
     */
    OPTIONS_OK,
    /**
     * The button that leaves the options unchanged.
     */
    OPTIONS_CANCEL,

    /**
     * The title of the menu of a paused game.
     */
    MENU_PAUSED,
    /**
     * The title of the menu of a game that runs on.
     */
    MENU_TITLE,
    /**
     * The button that closes the menu.
     */
    MENU_RESUME,
    /**
     * The button that opens the options.
     */
    MENU_OPTIONS,
    /**
     * The button that leaves a game.
     */
    MENU_LEAVE_GAME,
    /**
     * The button that leaves a replay.
     */
    MENU_LEAVE_REPLAY,
    /**
     * The question before the person leaves a game they play.
     */
    MENU_GIVE_UP_QUESTION,
    /**
     * The question before the person leaves a game they watch.
     */
    MENU_LEAVE_QUESTION,
    /**
     * The button that leaves.
     */
    MENU_LEAVE,
    /**
     * The button that stays.
     */
    MENU_STAY,

    /**
     * The button that closes a message.
     */
    POPUP_OK,

    /**
     * The caption of a map's size.
     */
    MAP_SIZE,
    /**
     * The caption of a map's start count.
     */
    MAP_STARTS,
    /**
     * The caption of a map's smog source count.
     */
    MAP_SMOG_SOURCES,
    /**
     * The caption of a map's resource site count.
     */
    MAP_RESOURCE_SITES,
    /**
     * The filter that shows the maps of every number of players.
     */
    MAP_FILTER_ALL,
    /**
     * The number of players of a map: {@code {0} players}.
     */
    MAP_PLAYERS,
    /**
     * The title of the list of maps.
     */
    MAP_CHOOSE,
    /**
     * The title of the description of a map.
     */
    MAP_DESCRIPTION,

    /**
     * The banner of a game the person watched.
     */
    OUTCOME_GAME_OVER,
    /**
     * The length of the game: {@code Game time {0}}.
     */
    OUTCOME_GAME_TIME,
    /**
     * The mark of a game with cheats.
     */
    OUTCOME_CHEATED,
    /**
     * The button that leaves the outcome.
     */
    OUTCOME_CONTINUE,
    /**
     * The caption of the player column.
     */
    OUTCOME_PLAYER,
    /**
     * The tab of the unit counts.
     */
    OUTCOME_UNITS,
    /**
     * The tab of the structure counts.
     */
    OUTCOME_STRUCTURES,
    /**
     * The tab of the resource counts.
     */
    OUTCOME_RESOURCES,
    /**
     * The column of the made units.
     */
    OUTCOME_MADE,
    /**
     * The column of the lost units or structures.
     */
    OUTCOME_LOST,
    /**
     * The column of the built structures.
     */
    OUTCOME_BUILT,
    /**
     * The column of a gathered resource: {@code {0} gathered}.
     */
    OUTCOME_GATHERED,
    /**
     * The column of a spent resource: {@code {0} spent}.
     */
    OUTCOME_SPENT,

    /**
     * The button that pauses a replay.
     */
    REPLAY_PAUSE,
    /**
     * The button that plays a paused replay.
     */
    REPLAY_PLAY,
    /**
     * The view of every side in a replay.
     */
    REPLAY_EVERYTHING,
    /**
     * The time of a finished replay: {@code {0}  End}.
     */
    REPLAY_ENDED,

    /**
     * The title of the replays screen.
     */
    REPLAYS_TITLE,
    /**
     * The title of the list of the replays.
     */
    REPLAYS_LIST,
    /**
     * The button that plays the chosen replay.
     */
    REPLAYS_PLAY,
    /**
     * The button that deletes the chosen replay.
     */
    REPLAYS_DELETE,
    /**
     * The button that leaves the replays screen.
     */
    REPLAYS_BACK,
    /**
     * The line of an empty replay folder.
     */
    REPLAYS_NONE,
    /**
     * The line of one replay.
     */
    REPLAYS_ONE,
    /**
     * The line of more replays: {@code {0} replays}.
     */
    REPLAYS_COUNT,
    /**
     * The line of a replay folder that cannot be read.
     */
    REPLAYS_NOT_READ,
    /**
     * The question before a replay is deleted.
     */
    REPLAYS_DELETE_QUESTION,
    /**
     * The button that keeps the replay.
     */
    REPLAYS_KEEP,
    /**
     * The message of a replay that cannot be deleted.
     */
    REPLAYS_NOT_DELETED,
    /**
     * The column of the replay dates.
     */
    REPLAYS_DATE,
    /**
     * The column of the replay maps.
     */
    REPLAYS_MAP,
    /**
     * The column of the replay lengths.
     */
    REPLAYS_LENGTH,

    /**
     * The name of a computer player.
     */
    SEAT_COMPUTER,
    /**
     * The name of a person without a name: {@code Player {0}}.
     */
    SEAT_PLAYER,
    /**
     * The name of the person in a skirmish.
     */
    SEAT_YOU,
    /**
     * The name of the opponent in a quick game.
     */
    SEAT_OPPONENT,

    /**
     * The failure of a network game whose machines differ.
     */
    NETWORK_OUT_OF_SYNC,
    /**
     * The failure of a lost network game.
     */
    NETWORK_CONNECTION_LOST,
    /**
     * The notice of a member who left: {@code {0} left the game.}.
     */
    NETWORK_LEFT,
    /**
     * The notice of a member whose connection was lost: {@code {0} lost the connection.}.
     */
    NETWORK_DROPPED,

    /**
     * The heading of the loading screen.
     */
    LOADING_TITLE,
    /**
     * The faction of a side that has not chosen one.
     */
    LOADING_RANDOM,
    /**
     * The tip about the smog.
     */
    LOADING_TIP_SMOG,
    /**
     * The tip about the smog sources.
     */
    LOADING_TIP_SOURCES,
    /**
     * The tip about the wrecks.
     */
    LOADING_TIP_WRECKS,
    /**
     * The tip about the resources.
     */
    LOADING_TIP_RESOURCES,
    /**
     * The message about a game that cannot be opened.
     */
    LOADING_FAILED,

    /**
     * The button that opens the missions of the campaign.
     */
    TITLE_CAMPAIGN,
    /**
     * The button that opens the game setup.
     */
    TITLE_SKIRMISH,
    /**
     * The button that opens the network rooms.
     */
    TITLE_MULTIPLAYER,
    /**
     * The button that opens the custom games.
     */
    TITLE_CUSTOM_GAMES,
    /**
     * The button that opens the replays.
     */
    TITLE_REPLAYS,
    /**
     * The button that opens the options.
     */
    TITLE_OPTIONS,
    /**
     * The button that opens the credits.
     */
    TITLE_CREDITS,
    /**
     * The button that ends the run.
     */
    TITLE_QUIT,

    /**
     * The title of the mission list.
     */
    CAMPAIGN_TITLE,
    /**
     * The line over the name of a mission: {@code Mission {0}} with its number in the act.
     */
    CAMPAIGN_MISSION_NUMBER,
    /**
     * The state of a mission that is done.
     */
    CAMPAIGN_DONE,
    /**
     * The state of a mission that can be played.
     */
    CAMPAIGN_OPEN,
    /**
     * The state of a mission that cannot be played yet.
     */
    CAMPAIGN_LOCKED,
    /**
     * The heading of the choice of the difficulty.
     */
    CAMPAIGN_DIFFICULTY,
    /**
     * The button that shows the briefing of the chosen mission.
     */
    CAMPAIGN_BRIEFING,
    /**
     * The button that goes on in a briefing.
     */
    CAMPAIGN_NEXT,
    /**
     * The button that skips the steps of a briefing.
     */
    CAMPAIGN_SKIP,
    /**
     * The button that starts a lost mission again.
     */
    CAMPAIGN_RETRY,
    /**
     * The button that returns from a mission to the mission list.
     */
    CAMPAIGN_MISSION_LIST,

    /**
     * The title of the credits.
     */
    CREDITS_TITLE,
    /**
     * The section of the game's makers.
     */
    CREDITS_GAME,
    /**
     * The line of the engine.
     */
    CREDITS_ENGINE,
    /**
     * The section of the fonts.
     */
    CREDITS_FONTS,
    /**
     * The line of a font: {@code {0} by {1}, {2}} with its name, author and licence.
     */
    CREDITS_FONT,
    /**
     * The section of the sounds.
     */
    CREDITS_SOUND,
    /**
     * The line of the recordings: {@code Recordings ({0}) from OpenGameArt by}.
     */
    CREDITS_RECORDINGS,
    /**
     * The button that leaves the credits.
     */
    CREDITS_BACK,

    /**
     * The state of a room with a free place.
     */
    ROOM_OPEN,
    /**
     * The state of a room without a free place.
     */
    ROOM_FULL,
    /**
     * The state of an open room with a password.
     */
    ROOM_PRIVATE,
    /**
     * The state of a room whose game started.
     */
    ROOM_IN_GAME,
    /**
     * The state of a room this machine cannot join.
     */
    ROOM_OTHER_VERSION,
    /**
     * The line of a room that is full.
     */
    ROOM_IS_FULL,
    /**
     * The message of a wrong password.
     */
    ROOM_WRONG_PASSWORD,
    /**
     * The line of a room whose game started.
     */
    ROOM_GAME_STARTED,
    /**
     * The line of a room of another version.
     */
    ROOM_VERSION_MISMATCH,
    /**
     * The line of a room of other content.
     */
    ROOM_CONTENT_MISMATCH,
    /**
     * The line of a room of another game.
     */
    ROOM_OTHER_GAME,
    /**
     * The line of a closed room.
     */
    ROOM_CLOSED,
    /**
     * The line of a room whose host left.
     */
    ROOM_HOST_LEFT,
    /**
     * The line of a person the host removed.
     */
    ROOM_REMOVED,
    /**
     * The line of a member who cannot be reached.
     */
    ROOM_MEMBER_UNREACHABLE,

    /**
     * The title of the popup that creates a room.
     */
    CREATE_ROOM_TITLE,
    /**
     * The caption of the room name.
     */
    CREATE_ROOM_NAME,
    /**
     * The caption of the observer count.
     */
    CREATE_ROOM_OBSERVERS,
    /**
     * The caption of the password of a room.
     */
    CREATE_ROOM_PASSWORD,
    /**
     * The button that creates the room.
     */
    CREATE_ROOM_CREATE,
    /**
     * The button that closes the popup.
     */
    CREATE_ROOM_CANCEL,

    /**
     * The title of the multiplayer screen.
     */
    MULTIPLAYER_TITLE,
    /**
     * The caption of the player name.
     */
    MULTIPLAYER_NAME,
    /**
     * The column of the room names.
     */
    MULTIPLAYER_ROOM,
    /**
     * The caption of the host of a room.
     */
    MULTIPLAYER_HOST,
    /**
     * The column of the room maps.
     */
    MULTIPLAYER_MAP,
    /**
     * The column of the room player counts.
     */
    MULTIPLAYER_PLAYERS,
    /**
     * The line with the number of places a room has for observers.
     */
    MULTIPLAYER_OBSERVERS,
    /**
     * The column of the room states.
     */
    MULTIPLAYER_STATE,
    /**
     * The button that searches again.
     */
    MULTIPLAYER_REFRESH,
    /**
     * The button that creates a room.
     */
    MULTIPLAYER_CREATE,
    /**
     * The button that joins the chosen room.
     */
    MULTIPLAYER_JOIN,
    /**
     * The button that leaves the multiplayer screen.
     */
    MULTIPLAYER_BACK,
    /**
     * The message of a room that cannot be opened.
     */
    MULTIPLAYER_NOT_OPENED,
    /**
     * The message of a room that cannot be joined.
     */
    MULTIPLAYER_NOT_JOINED,
    /**
     * The name of a new room: {@code {0}'s game} with the host's name.
     */
    MULTIPLAYER_ROOM_NAME,
    /**
     * The line below the local network.
     */
    MULTIPLAYER_LOCAL_HINT,
    /**
     * The line below Beacon.Link.
     */
    MULTIPLAYER_LINK_HINT,
    /**
     * The title of the list of rooms.
     */
    MULTIPLAYER_GAMES,
    /**
     * The title of the details of the chosen room.
     */
    MULTIPLAYER_DETAILS,
    /**
     * The line shown while no room is chosen.
     */
    MULTIPLAYER_CHOOSE,
    /**
     * The check box that hides the rooms this machine cannot join.
     */
    MULTIPLAYER_OPEN_ONLY,

    /**
     * The name of the local network.
     */
    NETWORK_LOCAL,
    /**
     * The status of a search that has not finished.
     */
    NETWORK_SEARCHING,
    /**
     * The status of a search that found no room.
     */
    NETWORK_NO_ROOMS,
    /**
     * The status of a search that found one room.
     */
    NETWORK_ONE_ROOM,
    /**
     * The status of a search that found rooms: {@code {0} rooms found}.
     */
    NETWORK_ROOMS,
    /**
     * The status of a local network that cannot be used.
     */
    NETWORK_LOCAL_UNAVAILABLE,
    /**
     * The status without a Beacon.Link session.
     */
    NETWORK_LINK_OFF,
    /**
     * The status of a Beacon.Link session that connects.
     */
    NETWORK_CONNECTING,
    /**
     * The status of a connected Beacon.Link session.
     */
    NETWORK_CONNECTED,
    /**
     * The status of a Beacon.Link session without peers.
     */
    NETWORK_NO_PEERS,

    /**
     * The band and level of a camp: {@code Band {0}/{1}, level {2}}.
     */
    CAMP_BAND,
    /**
     * The raise a camp runs: {@code Raising to level {0}}.
     */
    CAMP_RAISING,
    /**
     * The cost of the next raise of a camp: {@code Raise: {0}}.
     */
    CAMP_RAISE,

    /**
     * The title of the game setup.
     */
    SETUP_TITLE,
    /**
     * The section of the map.
     */
    SETUP_MAP,
    /**
     * The section of the sides.
     */
    SETUP_SIDES,
    /**
     * The column of the players.
     */
    SETUP_PLAYER,
    /**
     * The column of the factions.
     */
    SETUP_FACTION,
    /**
     * The column of the colours.
     */
    SETUP_COLOR,
    /**
     * The column of the teams.
     */
    SETUP_TEAM,
    /**
     * The faction choice drawn from the seed.
     */
    SETUP_RANDOM,
    /**
     * The state of an open start.
     */
    SETUP_OPEN,
    /**
     * The state of a closed start.
     */
    SETUP_CLOSED,
    /**
     * The state of a start a computer player holds.
     */
    SETUP_COMPUTER,
    /**
     * The name of a computer player with its level: {@code Computer ({0})}.
     */
    SETUP_COMPUTER_LEVEL,
    /**
     * The easy level of a computer player.
     */
    SETUP_EASY,
    /**
     * The normal level of a computer player.
     */
    SETUP_NORMAL,
    /**
     * The hard level of a computer player.
     */
    SETUP_HARD,
    /**
     * The choice of no team.
     */
    SETUP_NO_TEAM,
    /**
     * The first team.
     */
    SETUP_TEAM_1,
    /**
     * The second team.
     */
    SETUP_TEAM_2,
    /**
     * The third team.
     */
    SETUP_TEAM_3,
    /**
     * The fourth team.
     */
    SETUP_TEAM_4,
    /**
     * The mark between the two faction cards.
     */
    SETUP_VERSUS,
    /**
     * The reason the game cannot start without an opponent.
     */
    SETUP_NO_OPPONENT,
    /**
     * The button that starts the game.
     */
    SETUP_START,
    /**
     * The button that leaves the setup.
     */
    SETUP_BACK,

    /**
     * The title of a room.
     */
    ROOM_TITLE,
    /**
     * The status while this machine joins.
     */
    ROOM_JOINING,
    /**
     * The status while members are not ready: {@code Waiting for {0}} with their names.
     */
    ROOM_WAITING_FOR,
    /**
     * The status while too few players are in the room.
     */
    ROOM_WAITING_FOR_PLAYERS,
    /**
     * The status while every player is on one team.
     */
    ROOM_ONE_TEAM,
    /**
     * The status when everybody is ready.
     */
    ROOM_EVERYBODY_READY,
    /**
     * The status when the game starts.
     */
    ROOM_STARTING,
    /**
     * The countdown: {@code Starting in {0}} seconds.
     */
    ROOM_STARTING_IN,
    /**
     * The section of the slots.
     */
    ROOM_PLAYERS,
    /**
     * The mark of a ready member.
     */
    ROOM_READY_MARK,
    /**
     * The line of the observers: {@code Observers: {0}}.
     */
    ROOM_OBSERVERS,
    /**
     * The observers of a room without any.
     */
    ROOM_NO_OBSERVERS,
    /**
     * The button that makes the person an observer.
     */
    ROOM_OBSERVE,
    /**
     * The button that gives the person a slot.
     */
    ROOM_PLAY,
    /**
     * The button that sends a chat line.
     */
    ROOM_SEND,
    /**
     * The button that marks the person ready.
     */
    ROOM_READY,
    /**
     * The button that takes the ready mark back.
     */
    ROOM_NOT_READY,
    /**
     * The message of a lost room.
     */
    ROOM_CONNECTION_LOST,
    /**
     * The message of a map with fewer slots than players.
     */
    ROOM_MAP_REFUSED,
    /**
     * The message of a game that cannot start yet.
     */
    ROOM_NOT_STARTED,
    /**
     * The title of the chat of a room or a channel.
     */
    ROOM_CHAT,
    /**
     * The button that chooses another map for a room.
     */
    ROOM_CHANGE_MAP,

    /**
     * The button that lists the players of the channel.
     */
    LOBBY_PLAYERS,
    /**
     * The button that lists the friends.
     */
    LOBBY_FRIENDS,
    /**
     * The button that whispers to the chosen player.
     */
    LOBBY_WHISPER,
    /**
     * The button that makes the chosen player a friend.
     */
    LOBBY_ADD_FRIEND,
    /**
     * The button that removes the chosen friend.
     */
    LOBBY_REMOVE_FRIEND,
    /**
     * The button that hides what the chosen player writes.
     */
    LOBBY_BLOCK,
    /**
     * The button that shows what the chosen player writes again.
     */
    LOBBY_UNBLOCK,

    /**
     * The title of the custom games.
     */
    CUSTOM_TITLE,
    /**
     * The line of the custom games when the game has no custom map.
     */
    CUSTOM_NO_MAPS,
    /**
     * The name of a side the map controls.
     */
    CUSTOM_MAP_PLAYER,

    /**
     * The heading of the objectives a custom map shows.
     */
    TRIGGER_OBJECTIVES;

    /**
     * The names of the side colours in colour index order.
     */
    public static final @NotNull List<@NotNull GameText> COLOR_NAMES = List.of(
            COLOR_BLUE, COLOR_RED, COLOR_GREEN, COLOR_YELLOW,
            COLOR_PURPLE, COLOR_CYAN, COLOR_ORANGE, COLOR_GREY
    );

    private final @NotNull String translationKey;

    GameText() {
        this.translationKey = this.name().toLowerCase(Locale.ROOT);
    }

    /**
     * @return the key of the text in the table, the lowercase name
     */
    @Override
    public @NotNull String getTranslationKey() {
        return this.translationKey;
    }
}
