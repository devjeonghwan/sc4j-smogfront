package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.engine.mod.ModRun;
import org.fogofwarlabs.sc4j.manifest.settings.IntegerSetting;
import org.fogofwarlabs.sc4j.manifest.settings.SettingKey;
import org.fogofwarlabs.sc4j.manifest.settings.SettingsSchema;
import org.fogofwarlabs.sc4j.manifest.settings.StringSetting;
import org.fogofwarlabs.sc4j.manifest.settings.value.SettingValues;
import org.fogofwarlabs.sc4j.smogfront.campaign.CampaignLibrary;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameLanguage;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Declares the options the game's screens change and reads them from a run: the volume of the interface sounds and the volume of the
 * ambience, each in percent, the language of the texts, the name of the person at this machine, and the choices of the last skirmish. The
 * mod registers {@link #SCHEMA} as its in-game options, which the engine keeps in the options file of the mod's storage; the engine settings
 * of the run hold the sound volume, the music volume, the scroll speed, the interface size, the window mode and the vertical sync. The launch
 * option {@code --name} of {@link #LAUNCH_SCHEMA} names the person for one run, and {@code --campaign} names the campaign file the run plays
 * ({@link CampaignLibrary}).
 */
public final class SmogfrontOptions {
    /**
     * The volumes the options screen offers, in percent.
     */
    public static final @NotNull List<@NotNull Integer> VOLUMES = List.of(0, 25, 50, 75, 100);
    /**
     * The scroll speeds the options screen offers, in percent.
     */
    public static final @NotNull List<@NotNull Integer> SCROLL_SPEEDS = List.of(50, 75, 100, 150, 200);
    /**
     * The interface sizes the options screen offers, in percent.
     */
    public static final @NotNull List<@NotNull Integer> INTERFACE_SIZES = List.of(100, 125, 150, 175, 200);

    private static final int SILENT_VOLUME = 0;
    private static final int FULL_VOLUME = 100;
    private static final int DEFAULT_AMBIENCE_VOLUME = 75;

    private static final @NotNull String DEFAULT_PLAYER_NAME = "Player";
    private static final @NotNull String NO_NAME = "";

    private static final @NotNull String NO_CHOICE = "";
    private static final int FIRST_CHOICE = 0;

    private static final @NotNull IntegerSetting INTERFACE_VOLUME_SETTING = new IntegerSetting(
            "interfaceVolume", GameTexts.localize(GameText.SETTING_INTERFACE_VOLUME), null, false, FULL_VOLUME, null, SILENT_VOLUME, FULL_VOLUME
    );
    private static final @NotNull IntegerSetting AMBIENCE_VOLUME_SETTING = new IntegerSetting(
            "ambienceVolume", GameTexts.localize(GameText.SETTING_AMBIENCE_VOLUME), null, false, DEFAULT_AMBIENCE_VOLUME, null,
            SILENT_VOLUME, FULL_VOLUME
    );
    private static final @NotNull StringSetting LANGUAGE_SETTING = new StringSetting(
            "language", GameTexts.localize(GameText.SETTING_LANGUAGE), null, false, NO_CHOICE, null, null
    );

    private static final @NotNull StringSetting PLAYER_NAME_SETTING = new StringSetting(
            "playerName", GameTexts.localize(GameText.SETTING_PLAYER_NAME), null, false, DEFAULT_PLAYER_NAME, null, null
    );
    private static final @NotNull StringSetting LAUNCH_NAME_SETTING = new StringSetting(
            "name", GameTexts.localize(GameText.SETTING_PLAYER_NAME), null, false, NO_NAME, null, null
    );
    private static final @NotNull StringSetting LAUNCH_CAMPAIGN_SETTING = new StringSetting(
            "campaign", GameTexts.localize(GameText.SETTING_CAMPAIGN), null, false, CampaignLibrary.CAMPAIGN, null, null
    );

    private static final @NotNull StringSetting SKIRMISH_MAP_SETTING = new StringSetting(
            "skirmishMap", GameTexts.localize(GameText.SETTING_SKIRMISH_MAP), null, false, NO_CHOICE, null, null
    );
    private static final @NotNull IntegerSetting SKIRMISH_FACTION_SETTING = new IntegerSetting(
            "skirmishFaction", GameTexts.localize(GameText.SETTING_SKIRMISH_FACTION), null, false, FIRST_CHOICE, null, FIRST_CHOICE, null
    );
    private static final @NotNull IntegerSetting SKIRMISH_COLOR_SETTING = new IntegerSetting(
            "skirmishColor", GameTexts.localize(GameText.SETTING_SKIRMISH_COLOR), null, false, FIRST_CHOICE, null, FIRST_CHOICE, null
    );
    private static final @NotNull StringSetting SKIRMISH_OPPONENTS_SETTING = new StringSetting(
            "skirmishOpponents", GameTexts.localize(GameText.SETTING_SKIRMISH_OPPONENTS), null, false, NO_CHOICE, null, null
    );
    private static final @NotNull StringSetting SKIRMISH_TEAMS_SETTING = new StringSetting(
            "skirmishTeams", GameTexts.localize(GameText.SETTING_SKIRMISH_TEAMS), null, false, NO_CHOICE, null, null
    );

    /**
     * The key of the volume of the interface sounds and the alerts in percent, under the sound volume of the engine settings.
     */
    public static final @NotNull SettingKey<Integer> INTERFACE_VOLUME = INTERFACE_VOLUME_SETTING.getKey();
    /**
     * The key of the volume of the ambience in percent, under the sound volume of the engine settings.
     */
    public static final @NotNull SettingKey<Integer> AMBIENCE_VOLUME = AMBIENCE_VOLUME_SETTING.getKey();
    /**
     * The key of the tag of the language of the game's texts ({@link GameLanguage}), empty for the language of the run's locale.
     */
    public static final @NotNull SettingKey<String> LANGUAGE = LANGUAGE_SETTING.getKey();

    /**
     * The key of the name of the person at this machine in a network game.
     */
    public static final @NotNull SettingKey<String> PLAYER_NAME = PLAYER_NAME_SETTING.getKey();
    /**
     * The key of the launch option that names the person at this machine for one run, empty if the run was started without it.
     */
    public static final @NotNull SettingKey<String> LAUNCH_NAME = LAUNCH_NAME_SETTING.getKey();
    /**
     * The key of the launch option that names the campaign file of the run ({@link CampaignLibrary#load}).
     */
    public static final @NotNull SettingKey<String> LAUNCH_CAMPAIGN = LAUNCH_CAMPAIGN_SETTING.getKey();

    /**
     * The key of the name of the map reference of the last skirmish, empty before the first.
     */
    public static final @NotNull SettingKey<String> SKIRMISH_MAP = SKIRMISH_MAP_SETTING.getKey();
    /**
     * The key of the faction choice of the person in the last skirmish, an index of the setup screen's faction choices.
     */
    public static final @NotNull SettingKey<Integer> SKIRMISH_FACTION = SKIRMISH_FACTION_SETTING.getKey();
    /**
     * The key of the colour index of the person in the last skirmish.
     */
    public static final @NotNull SettingKey<Integer> SKIRMISH_COLOR = SKIRMISH_COLOR_SETTING.getKey();
    /**
     * The key of what held the other starts in the last skirmish, in start order with commas between them: the name of a computer player's
     * level, {@code open} or {@code closed}.
     */
    public static final @NotNull SettingKey<String> SKIRMISH_OPPONENTS = SKIRMISH_OPPONENTS_SETTING.getKey();
    /**
     * The key of the team choices of the starts in the last skirmish, in start order with commas between them, the person's first: {@code 0}
     * for no team, else the team from {@code 1}.
     */
    public static final @NotNull SettingKey<String> SKIRMISH_TEAMS = SKIRMISH_TEAMS_SETTING.getKey();

    /**
     * The most characters of a player name.
     */
    public static final int MAXIMUM_NAME_LENGTH = 16;

    /**
     * The schema of the game's in-game options.
     */
    public static final @NotNull SettingsSchema SCHEMA = SettingsSchema.of(List.of(INTERFACE_VOLUME_SETTING, AMBIENCE_VOLUME_SETTING,
                                                                                   LANGUAGE_SETTING, PLAYER_NAME_SETTING,
                                                                                   SKIRMISH_MAP_SETTING, SKIRMISH_FACTION_SETTING,
                                                                                   SKIRMISH_COLOR_SETTING, SKIRMISH_OPPONENTS_SETTING,
                                                                                   SKIRMISH_TEAMS_SETTING));
    /**
     * The schema of the launch options of the game's client: {@code --name <name>} names the person at this machine for the run,
     * {@code --campaign <name>} the campaign file of the run.
     */
    public static final @NotNull SettingsSchema LAUNCH_SCHEMA = SettingsSchema.of(List.of(LAUNCH_NAME_SETTING, LAUNCH_CAMPAIGN_SETTING));


    /**
     * Makes a typed text a player name: without leading and trailing blanks and control characters, at most {@value #MAXIMUM_NAME_LENGTH}
     * characters.
     *
     * @param text the typed text
     * @return the name, empty if the text holds none
     */
    public static @NotNull String cleanName(@NotNull String text) {
        StringBuilder name = new StringBuilder();

        for (int index = 0; index < text.length() && name.length() < MAXIMUM_NAME_LENGTH; index++) {
            char character = text.charAt(index);

            if (!Character.isISOControl(character) && !Character.isSurrogate(character)) {
                name.append(character);
            }
        }

        return name.toString().strip();
    }


    private final @NotNull ModRun run;

    private @NotNull String launchName;

    /**
     * Creates a {@link SmogfrontOptions} instance over the options and the engine settings of a run.
     *
     * @param run        the mod's run
     * @param launchName the name the run's launch options give the person at this machine, empty for none
     */
    public SmogfrontOptions(@NotNull ModRun run, @NotNull String launchName) {
        this.run = run;

        this.launchName = cleanName(launchName);
    }

    /**
     * @return the engine settings of the run, which the client applies as soon as they change
     */
    public @NotNull SettingValues getSettings() {
        return this.run.getContext().getSettings();
    }

    /**
     * @return the in-game options of the run, the values of {@link #SCHEMA}
     */
    public @NotNull SettingValues getGameOptions() {
        return this.run.getOptions();
    }

    /**
     * @return the name of the person at this machine: the name of the run's launch options, else the name of the in-game options
     */
    public @NotNull String getPlayerName() {
        String stored = cleanName(this.run.getOptions().get(PLAYER_NAME));

        return !this.launchName.isEmpty() ? this.launchName : stored.isEmpty() ? DEFAULT_PLAYER_NAME : stored;
    }

    /**
     * @return the language of the game's texts: the stored choice, else the language of the run's locale, else English
     */
    public @NotNull GameLanguage getLanguage() {
        String tag = this.run.getOptions().get(LANGUAGE);

        return GameLanguage.of(tag.isEmpty() ? this.run.getContext().getLocale() : Locale.forLanguageTag(tag));
    }

    /**
     * Sets the language of the game's texts in the in-game options and as the current locale of the run.
     *
     * @param language the language
     */
    public void setLanguage(@NotNull GameLanguage language) {
        this.run.getOptions().set(LANGUAGE, language.getTag());
        this.run.getContext().setLocale(language.getLocale());
    }

    /**
     * Sets the name of the person at this machine in the in-game options, which replaces the name of the run's launch options. A text that
     * holds no name changes nothing.
     *
     * @param name the typed name
     */
    public void setPlayerName(@NotNull String name) {
        String cleaned = cleanName(name);

        if (cleaned.isEmpty() || cleaned.equals(this.getPlayerName())) {
            return;
        }

        this.launchName = NO_NAME;

        this.run.getOptions().set(PLAYER_NAME, cleaned);
    }


    /**
     * Writes the engine settings and the in-game options of the run to their files.
     *
     * @throws IOException if a file cannot be written
     */
    public void save() throws IOException {
        this.run.saveSettings();
    }
}
