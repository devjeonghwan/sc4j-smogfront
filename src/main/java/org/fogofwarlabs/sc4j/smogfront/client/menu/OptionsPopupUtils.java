package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.base.log.Logger;
import org.fogofwarlabs.sc4j.engine.app.form.SettingsFormBinding;
import org.fogofwarlabs.sc4j.engine.client.ui.*;
import org.fogofwarlabs.sc4j.manifest.settings.EngineSettings;
import org.fogofwarlabs.sc4j.manifest.settings.SettingKey;
import org.fogofwarlabs.sc4j.manifest.settings.form.SettingsForm;
import org.fogofwarlabs.sc4j.manifest.settings.value.SettingValues;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.sound.SmogfrontSounds;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameLanguage;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.client.ui.Heading;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceThemeUtils;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Shows the options as a modal popup on a panel over the client's current scene, at the scale of the menus, in three tabs: Sound (the sound
 * and the music volume of the run's engine settings, {@link EngineSettings}, and the interface and the ambience volume of the game's options,
 * {@link SmogfrontOptions}, each a slider), Game (the scroll speed, a slider, and the language of the texts, a list of the languages each in
 * its own name) and Display (the interface size, the window mode and the vertical sync, each a list of its choices). OK applies the values and
 * saves both, and a changed language shows in the menus at once; Cancel and Escape leave the values as they were. A slider starts at the step
 * nearest to the stored value; a value the lists do not offer shows no selection and stays.
 */
public final class OptionsPopupUtils {
    private static final @NotNull Logger LOGGER = Logger.of(OptionsPopupUtils.class);

    private static final int WIDTH = 560;
    private static final int TAB_WIDTH = 120;
    private static final int ROW_STEP = MenuForm.ROW_HEIGHT + MenuForm.ROW_GAP;
    private static final int TAB_ROWS = 4;
    private static final int VALUE_WIDTH = 56;
    private static final float CAPTION_SHARE = 0.4f;

    private static final @NotNull String NAME = "options";
    private static final @NotNull List<@NotNull GameText> TABS = List.of(GameText.OPTIONS_SOUND, GameText.OPTIONS_GAME, GameText.OPTIONS_DISPLAY);
    private static final int SOUND_TAB = 0;
    private static final int GAME_TAB = 1;
    private static final int DISPLAY_TAB = 2;

    private static final @NotNull String PERCENT_SUFFIX = "%";

    private static final @NotNull List<@NotNull GameText> WINDOW_MODE_NAMES = List.of(GameText.OPTIONS_WINDOWED, GameText.OPTIONS_BORDERLESS,
                                                                                      GameText.OPTIONS_FULL_SCREEN);
    private static final @NotNull List<@NotNull GameText> VSYNC_NAMES = List.of(GameText.OPTIONS_OFF, GameText.OPTIONS_ON, GameText.OPTIONS_ADAPTIVE);

    private static final @NotNull List<@NotNull SettingKey<?>> SHOWN_SETTINGS = List.of(EngineSettings.SOUND_VOLUME, EngineSettings.MUSIC_VOLUME,
                                                                                        EngineSettings.SCROLL_SPEED, EngineSettings.UI_SCALE,
                                                                                        EngineSettings.WINDOW_MODE, EngineSettings.VSYNC);
    private static final @NotNull List<@NotNull SettingKey<?>> SHOWN_OPTIONS = List.of(SmogfrontOptions.INTERFACE_VOLUME,
                                                                                       SmogfrontOptions.AMBIENCE_VOLUME);

    /**
     * A slider of the popup and the line that shows its value.
     */
    private static final class OptionSlider {
        private final @NotNull Slider slider;
        private final @NotNull Label value;

        private OptionSlider(@NotNull Slider slider, @NotNull Label value) {
            this.slider = slider;
            this.value  = value;
        }

        /**
         * Shows the field of a setting in the slider, a stop for each offered value, and keeps the line at the name of the slider's value.
         */
        private void attach(@NotNull SettingsFormBinding form, @NotNull LayerController controller, @NotNull SettingKey<Integer> key,
                            @NotNull List<@NotNull Integer> values, @NotNull List<@NotNull String> names) {
            form.attachSlider(controller, this.slider, key, values);
            controller.bind(this.slider).onChanged(changed -> this.value.setText(names.get(changed.getValue())));

            this.value.setText(names.get(this.slider.getValue()));
        }
    }

    /**
     * Opens the options over the client's current scene.
     *
     * @param shared the shared services of the game's scenes
     * @return the open popup's layer
     */
    public static @NotNull UiLayer open(@NotNull SmogfrontClient shared) {
        SmogfrontOptions options = shared.getOptions();
        GameTexts texts = shared.getTexts();
        UiLayerStack layers = shared.getClient().getLayers();
        SettingValues settings = options.getSettings();
        SettingValues gameOptions = options.getGameOptions();
        SettingsFormBinding settingsForm = new SettingsFormBinding(SettingsForm.create(settings, SHOWN_SETTINGS));
        SettingsFormBinding optionsForm = new SettingsFormBinding(SettingsForm.create(gameOptions, SHOWN_OPTIONS));
        MenuForm form = MenuForm.createPopup(shared, NAME, WIDTH);
        List<List<Widget>> tabWidgets = new ArrayList<>();
        List<Button> tabs = new ArrayList<>();

        form.addTitle(texts.get(GameText.OPTIONS_TITLE));

        for (int index = 0; index < TABS.size(); index++) {
            Button tab = form.addWidget(new Button(texts.get(TABS.get(index))), index * TAB_WIDTH, TAB_WIDTH, MenuForm.SMALL_HEIGHT);

            tab.setStyleKey(InterfaceThemeUtils.TAB);
            tab.setTextAlignment(TextAlignment.CENTER);

            tabs.add(tab);
            tabWidgets.add(new ArrayList<>());
        }

        form.addSpace(MenuForm.SMALL_HEIGHT + 2 * MenuForm.ROW_GAP);

        List<Widget> sound = tabWidgets.get(SOUND_TAB);
        List<Widget> game = tabWidgets.get(GAME_TAB);
        List<Widget> shown = tabWidgets.get(DISPLAY_TAB);

        OptionSlider soundVolume = addSlider(form, sound, 0, texts.get(GameText.OPTIONS_SOUND_VOLUME));
        OptionSlider musicVolume = addSlider(form, sound, 1, texts.get(GameText.OPTIONS_MUSIC_VOLUME));
        OptionSlider interfaceVolume = addSlider(form, sound, 2, texts.get(GameText.OPTIONS_INTERFACE_VOLUME));
        OptionSlider ambienceVolume = addSlider(form, sound, 3, texts.get(GameText.OPTIONS_AMBIENCE_VOLUME));
        OptionSlider scrollSpeed = addSlider(form, game, 0, texts.get(GameText.OPTIONS_SCROLL_SPEED));
        ComboBox language = addChoice(form, game, 1, texts.get(GameText.OPTIONS_LANGUAGE));
        ComboBox interfaceSize = addChoice(form, shown, 0, texts.get(GameText.OPTIONS_INTERFACE_SIZE));
        ComboBox windowMode = addChoice(form, shown, 1, texts.get(GameText.OPTIONS_WINDOW_MODE));
        ComboBox vsync = addChoice(form, shown, 2, texts.get(GameText.OPTIONS_VSYNC));
        List<String> volumeNames = describe(texts, SmogfrontOptions.VOLUMES, true);
        List<String> speedNames = describe(texts, SmogfrontOptions.SCROLL_SPEEDS, false);
        List<String> languageNames = new ArrayList<>();

        for (GameLanguage shownLanguage : GameLanguage.values()) {
            languageNames.add(shownLanguage.getName());
        }

        language.setEntries(languageNames);
        language.setSelection(texts.getLanguage().ordinal());

        form.addSpace(TAB_ROWS * ROW_STEP + MenuForm.ROW_GAP);

        List<Button> buttons = form.addButtons(texts.get(GameText.OPTIONS_OK), texts.get(GameText.OPTIONS_CANCEL));
        Button accept = buttons.getFirst();
        Button cancel = buttons.getLast();
        UiLayer popup = form.build();
        LayerController controller = popup.getController();

        soundVolume.attach(settingsForm, controller, EngineSettings.SOUND_VOLUME, SmogfrontOptions.VOLUMES, volumeNames);
        musicVolume.attach(settingsForm, controller, EngineSettings.MUSIC_VOLUME, SmogfrontOptions.VOLUMES, volumeNames);
        interfaceVolume.attach(optionsForm, controller, SmogfrontOptions.INTERFACE_VOLUME, SmogfrontOptions.VOLUMES, volumeNames);
        ambienceVolume.attach(optionsForm, controller, SmogfrontOptions.AMBIENCE_VOLUME, SmogfrontOptions.VOLUMES, volumeNames);
        scrollSpeed.attach(settingsForm, controller, EngineSettings.SCROLL_SPEED, SmogfrontOptions.SCROLL_SPEEDS, speedNames);

        settingsForm.attachChoice(controller, interfaceSize, EngineSettings.UI_SCALE, SmogfrontOptions.INTERFACE_SIZES,
                                  describe(texts, SmogfrontOptions.INTERFACE_SIZES, false));
        settingsForm.attachChoice(controller, windowMode, EngineSettings.WINDOW_MODE, EngineSettings.WINDOW_MODE_OPTIONS,
                                  texts.getAll(WINDOW_MODE_NAMES));
        settingsForm.attachChoice(controller, vsync, EngineSettings.VSYNC, EngineSettings.VSYNC_OPTIONS, texts.getAll(VSYNC_NAMES));

        showTab(tabs, tabWidgets, SOUND_TAB);

        accept.setDefault(true);
        cancel.setCancel(true);

        shared.getSounds().bind(controller);

        for (int index = 0; index < tabs.size(); index++) {
            int tab = index;

            controller.bind(tabs.get(index)).onActivated(button -> showTab(tabs, tabWidgets, tab));
        }

        controller.bind(accept).onActivated(button -> {
            settingsForm.apply(settings);
            optionsForm.apply(gameOptions);
            layers.remove(popup);

            options.setLanguage(GameLanguage.values()[Math.clamp(language.getSelection(), 0, GameLanguage.values().length - 1)]);
            save(options);
        });
        controller.bind(cancel).onActivated(button -> layers.remove(popup));

        layers.push(popup);
        shared.getSounds().playInterface(SmogfrontSounds.MENU_OPEN);

        return popup;
    }

    private static void showTab(@NotNull List<@NotNull Button> tabs, @NotNull List<@NotNull List<@NotNull Widget>> tabWidgets, int shown) {
        for (int index = 0; index < tabs.size(); index++) {
            tabs.get(index).setSelected(index == shown);

            for (Widget widget : tabWidgets.get(index)) {
                widget.setVisible(index == shown);
            }
        }
    }

    /**
     * Adds a slider in a row of a tab beside its caption, with the line of its value on the right.
     */
    private static @NotNull OptionSlider addSlider(@NotNull MenuForm form, @NotNull List<@NotNull Widget> widgets, int row, @NotNull String caption) {
        int inner = form.getInnerWidth();
        int captionWidth = (int) (inner * CAPTION_SHARE);
        int sliderWidth = inner - captionWidth - VALUE_WIDTH - MenuForm.ROW_GAP;
        int below = row * ROW_STEP;
        Heading heading = form.addWidget(new Heading(caption, Heading.Level.CAPTION), 0, below, captionWidth, MenuForm.ROW_HEIGHT);
        Slider slider = form.addWidget(new Slider(), captionWidth, below, sliderWidth, MenuForm.ROW_HEIGHT);
        Label value = form.addWidget(new Label(""), inner - VALUE_WIDTH, below, VALUE_WIDTH, MenuForm.ROW_HEIGHT);

        value.setTextAlignment(TextAlignment.RIGHT);

        widgets.add(heading);
        widgets.add(slider);
        widgets.add(value);

        return new OptionSlider(slider, value);
    }

    /**
     * Adds a list of choices in a row of a tab beside its caption.
     */
    private static @NotNull ComboBox addChoice(@NotNull MenuForm form, @NotNull List<@NotNull Widget> widgets, int row, @NotNull String caption) {
        int inner = form.getInnerWidth();
        int captionWidth = (int) (inner * CAPTION_SHARE);
        int below = row * ROW_STEP;
        Heading heading = form.addWidget(new Heading(caption, Heading.Level.CAPTION), 0, below, captionWidth, MenuForm.ROW_HEIGHT);
        ComboBox box = form.addWidget(new ComboBox(), captionWidth, below, inner - captionWidth, MenuForm.ROW_HEIGHT);

        widgets.add(heading);
        widgets.add(box);

        return box;
    }

    private static @NotNull List<@NotNull String> describe(@NotNull GameTexts texts, @NotNull List<@NotNull Integer> percents, boolean silent) {
        List<String> names = new ArrayList<>(percents.size());

        for (int percent : percents) {
            names.add(silent && percent == 0 ? texts.get(GameText.OPTIONS_OFF) : percent + PERCENT_SUFFIX);
        }

        return names;
    }

    private static void save(@NotNull SmogfrontOptions options) {
        try {
            options.save();
        } catch (IOException exception) {
            LOGGER.warning("OPTIONS NOT STORED: {0}", exception.getMessage());
        }
    }

    private OptionsPopupUtils() {
    }
}
