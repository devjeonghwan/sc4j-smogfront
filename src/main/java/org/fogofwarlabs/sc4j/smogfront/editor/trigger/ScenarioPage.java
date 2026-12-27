package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.Container;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.engine.content.type.Faction;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariable;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariableScope;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorMap;
import org.fogofwarlabs.sc4j.smogfront.editor.ui.*;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * Edits the declarations of a custom map that triggers name: the map's description, the players, forces, variables, counters, named units and
 * texts, each text in English and Korean. The left lists them under their headings; the right edits the chosen one in place. A rename changes
 * every trigger that names the old name ({@link TriggerReferences}); a removal of one that triggers still use is refused with where it is used.
 */
final class ScenarioPage extends Container {
    private static final float LIST_SHARE = 0.3f;
    private static final float LIST_MINIMUM = 240;
    private static final float LIST_MAXIMUM = 380;
    private static final float LIST_LINE_SHARE = 1.5f;
    private static final float FIELDS_MAXIMUM = 560;
    private static final float BUTTON_EXTRA_HEIGHT = 4;
    private static final float NOTE_EXTRA_WIDTH = 8;
    private static final @NotNull String INDENT = "   ";

    private static final int MAXIMUM_COORDINATE = 1 << 20;
    private static final int MAXIMUM_START = 1_000_000_000;

    private static final @NotNull String KOREAN = "ko";
    private static final @NotNull List<@NotNull MapPlayerController> CONTROLLERS = List.of(MapPlayerController.values());
    private static final @NotNull List<@NotNull TriggerVariableScope> SCOPES = List.of(TriggerVariableScope.GAME, TriggerVariableScope.PLAYER);

    /**
     * Names a group of declarations.
     */
    private enum Section {
        INFO(TriggerText.SECTION_INFO, TriggerText.SECTION_INFO),
        PLAYERS(TriggerText.SECTION_PLAYERS, TriggerText.SECTION_PLAYERS),
        FORCES(TriggerText.SECTION_FORCES, TriggerText.ADD_FORCE),
        VARIABLES(TriggerText.SECTION_VARIABLES, TriggerText.ADD_VARIABLE),
        COUNTERS(TriggerText.SECTION_COUNTERS, TriggerText.ADD_COUNTER),
        NAMED_UNITS(TriggerText.SECTION_NAMED_UNITS, TriggerText.ADD_NAMED_UNIT),
        TEXTS(TriggerText.SECTION_TEXTS, TriggerText.ADD_TEXT);

        private final @NotNull TriggerText title;
        private final @NotNull TriggerText added;

        Section(@NotNull TriggerText title, @NotNull TriggerText added) {
            this.title = title;
            this.added = added;
        }
    }

    /**
     * Takes a changed text.
     */
    @FunctionalInterface
    private interface TextChange {
        /**
         * Applies a changed text.
         *
         * @param text the text
         */
        void apply(@NotNull MapText text);
    }

    /**
     * Holds one row of the list: a heading or a declaration.
     */
    private static final class Row {
        private final @NotNull Section section;
        private final int index;

        private Row(@NotNull Section section, int index) {
            this.section = section;
            this.index   = index;
        }
    }

    /**
     * Makes copies of a player with one value changed.
     */
    private static final class PlayerDraft {
        private final @NotNull MapPlayer player;

        private PlayerDraft(@NotNull MapPlayer player) {
            this.player = player;
        }


        private @NotNull MapPlayer with(@NotNull MapPlayerController controller, @Nullable Faction faction, @Nullable MapForce force,
                                        @Nullable MapText name, int startResources, boolean startUnits) {
            return new MapPlayer(this.player.getSlotIndex(), controller, faction, force, name, startResources, startUnits);
        }

        private @NotNull MapPlayer withController(@NotNull MapPlayerController controller) {
            MapPlayer old = this.player;

            return this.with(controller, old.getFaction(), old.getForce(), old.getName(), old.getStartResources(), old.hasStartUnits());
        }

        private @NotNull MapPlayer withFaction(@Nullable Faction faction) {
            MapPlayer old = this.player;

            return this.with(old.getController(), faction, old.getForce(), old.getName(), old.getStartResources(), old.hasStartUnits());
        }

        private @NotNull MapPlayer withForce(@Nullable MapForce force) {
            MapPlayer old = this.player;

            return this.with(old.getController(), old.getFaction(), force, old.getName(), old.getStartResources(), old.hasStartUnits());
        }

        private @NotNull MapPlayer withName(@Nullable MapText name) {
            MapPlayer old = this.player;

            return this.with(old.getController(), old.getFaction(), old.getForce(), name, old.getStartResources(), old.hasStartUnits());
        }

        private @NotNull MapPlayer withStartResources(int startResources) {
            MapPlayer old = this.player;

            return this.with(old.getController(), old.getFaction(), old.getForce(), old.getName(), startResources, old.hasStartUnits());
        }

        private @NotNull MapPlayer withStartUnits(boolean startUnits) {
            MapPlayer old = this.player;

            return this.with(old.getController(), old.getFaction(), old.getForce(), old.getName(), old.getStartResources(), startUnits);
        }
    }

    /**
     * Makes copies of a counter with one value changed.
     */
    private static final class CounterDraft {
        private final @NotNull EventCounter counter;

        private CounterDraft(@NotNull EventCounter counter) {
            this.counter = counter;
        }


        private @NotNull EventCounter withVariable(@NotNull TriggerVariable variable) {
            EventCounter old = this.counter;

            return new EventCounter(variable, old.getEvent(), old.getUnitType(), old.getSlotIndex(), old.getLocation());
        }

        private @NotNull EventCounter withEvent(EventCounter.@NotNull Event event) {
            EventCounter old = this.counter;

            return new EventCounter(old.getVariable(), event, old.getUnitType(), old.getSlotIndex(), old.getLocation());
        }

        private @NotNull EventCounter withUnitType(@Nullable UnitType unitType) {
            EventCounter old = this.counter;

            return new EventCounter(old.getVariable(), old.getEvent(), unitType, old.getSlotIndex(), old.getLocation());
        }

        private @NotNull EventCounter withSlot(int slot) {
            EventCounter old = this.counter;

            return new EventCounter(old.getVariable(), old.getEvent(), old.getUnitType(), slot, old.getLocation());
        }

        private @NotNull EventCounter withLocation(@Nullable String location) {
            EventCounter old = this.counter;

            return new EventCounter(old.getVariable(), old.getEvent(), old.getUnitType(), old.getSlotIndex(), location);
        }
    }

    /**
     * Makes copies of a named unit with one value changed.
     */
    private static final class UnitDraft {
        private final @NotNull NamedUnit unit;

        private UnitDraft(@NotNull NamedUnit unit) {
            this.unit = unit;
        }


        private @NotNull NamedUnit withType(@NotNull UnitType type) {
            NamedUnit old = this.unit;

            return new NamedUnit(old.getName(), type, old.getSlotIndex(), old.getX(), old.getY(), old.getHealth(), old.isInvincible());
        }

        private @NotNull NamedUnit withSlot(int slot) {
            NamedUnit old = this.unit;

            return new NamedUnit(old.getName(), old.getType(), slot, old.getX(), old.getY(), old.getHealth(), old.isInvincible());
        }

        private @NotNull NamedUnit withX(int x) {
            NamedUnit old = this.unit;

            return new NamedUnit(old.getName(), old.getType(), old.getSlotIndex(), x, old.getY(), old.getHealth(), old.isInvincible());
        }

        private @NotNull NamedUnit withY(int y) {
            NamedUnit old = this.unit;

            return new NamedUnit(old.getName(), old.getType(), old.getSlotIndex(), old.getX(), y, old.getHealth(), old.isInvincible());
        }

        private @NotNull NamedUnit withHealth(int health) {
            NamedUnit old = this.unit;

            return new NamedUnit(old.getName(), old.getType(), old.getSlotIndex(), old.getX(), old.getY(), health, old.isInvincible());
        }

        private @NotNull NamedUnit withInvincible(boolean invincible) {
            NamedUnit old = this.unit;

            return new NamedUnit(old.getName(), old.getType(), old.getSlotIndex(), old.getX(), old.getY(), old.getHealth(), invincible);
        }
    }

    /**
     * Finds the place of a value in a list, which may refuse {@code null}.
     *
     * @return the place, or {@code -1} for no value and for a value the list does not hold
     */
    private static <T> int findPlace(@NotNull List<T> values, @Nullable T value) {
        return value != null ? values.indexOf(value) : -1;
    }

    private static boolean isBlank(@NotNull MapText text) {
        return text.getTranslations().values().stream().allMatch(String::isBlank);
    }


    private final @NotNull TriggerWindow window;
    private final @NotNull EditorSkin skin;
    private final @NotNull TriggerTexts texts;
    private final @NotNull TriggerReferences references;

    private final @NotNull ListView list;
    private final @NotNull EditorButton add;
    private final @NotNull EditorButton remove;
    private final @NotNull EditorButton makeCustom;
    private final @NotNull PropertyList fields;
    private final @NotNull TextLabel usage;
    private final @NotNull TextLabel problem;

    private final @NotNull List<@NotNull Row> rows;

    private @NotNull Section section;
    private int chosen;

    /**
     * Creates a {@link ScenarioPage} instance.
     *
     * @param window     the window that shows the page
     * @param skin       the skin
     * @param texts      the texts of the window
     * @param references the references of triggers to the declarations
     */
    ScenarioPage(@NotNull TriggerWindow window, @NotNull EditorSkin skin, @NotNull TriggerTexts texts, @NotNull TriggerReferences references) {
        this.window     = window;
        this.skin       = skin;
        this.texts      = texts;
        this.references = references;

        this.list       = new ListView(skin);
        this.add        = new EditorButton(skin, "", "add", this::showAddMenu);
        this.remove     = new EditorButton(skin, "", "remove", this::removeItem);
        this.makeCustom = new EditorButton(skin, texts.get(TriggerText.MAKE_CUSTOM), this::makeCustom);
        this.fields     = new PropertyList(skin);
        this.usage      = new TextLabel(skin, "");
        this.problem    = new TextLabel(skin, "");

        this.rows = new ArrayList<>();

        this.section = Section.INFO;
        this.chosen  = 0;

        this.add.setTooltip(texts.get(TriggerText.ADD_ITEM));
        this.remove.setTooltip(texts.get(TriggerText.REMOVE_ITEM));
        this.makeCustom.setPrimary(true);
        this.usage.setColor(EditorSkin.TEXT_MUTED);
        this.problem.setColor(EditorSkin.DANGER);
        this.list.setOnSelected(this::chooseRow);

        this.add(this.list);
        this.add(this.add);
        this.add(this.remove);
        this.add(this.makeCustom);
        this.add(this.fields);
        this.add(this.usage);
        this.add(this.problem);
    }


    private @NotNull EditorMap getMap() {
        return this.window.getHost().getMap();
    }

    private @Nullable CustomMapData findCustomMap() {
        CustomMapData customMap = this.getMap().getCustomMap();

        return customMap != null && customMap.isCustom() ? customMap : null;
    }

    private @NotNull SmogfrontClient getShared() {
        return this.window.getShared();
    }

    private @NotNull String getLanguage() {
        return this.window.getValues().getLanguageTag();
    }

    /**
     * Reads the map again and shows what it holds.
     */
    void refresh() {
        CustomMapData customMap = this.findCustomMap();
        boolean custom = customMap != null;

        this.list.setVisible(custom);
        this.add.setVisible(custom);
        this.remove.setVisible(custom);
        this.fields.setVisible(custom);
        this.makeCustom.setVisible(!custom);
        this.usage.setText(custom ? "" : this.texts.get(TriggerText.MELEE_MAP));
        this.problem.setText("");

        if (customMap == null) {
            this.place();

            return;
        }

        this.chosen = Math.min(this.chosen, this.countItems(customMap, this.section) - 1);

        if (this.chosen < 0 && this.section != Section.INFO) {
            this.chosen = -1;
        }

        this.refreshList(customMap);
        this.refreshFields(customMap);
        this.place();
    }

    private int countItems(@NotNull CustomMapData customMap, @NotNull Section shown) {
        return switch (shown) {
            case INFO -> 1;
            case PLAYERS -> customMap.getPlayers().size();
            case FORCES -> customMap.getForces().size();
            case VARIABLES -> customMap.getVariables().size();
            case COUNTERS -> customMap.getCounters().size();
            case NAMED_UNITS -> customMap.getNamedUnits().size();
            case TEXTS -> customMap.getTexts().size();
        };
    }

    private void refreshList(@NotNull CustomMapData customMap) {
        List<ListEntry> entries = new ArrayList<>();
        int selection = ListView.NO_SELECTION;

        this.rows.clear();

        for (Section shown : Section.values()) {
            int count = this.countItems(customMap, shown);

            this.rows.add(new Row(shown, -1));

            if (shown == Section.INFO) {
                entries.add(ListEntry.of(this.texts.get(shown.title)));

                if (this.section == Section.INFO) {
                    selection = entries.size() - 1;
                }

                continue;
            }

            entries.add(ListEntry.heading(this.texts.get(shown.title), Integer.toString(count)));

            for (int index = 0; index < count; index++) {
                if (shown == this.section && index == this.chosen) {
                    selection = entries.size();
                }

                this.rows.add(new Row(shown, index));
                entries.add(ListEntry.of(INDENT + this.describeItem(customMap, shown, index)));
            }
        }

        this.list.setEntries(entries);
        this.list.setSelection(selection);
        this.add.setEnabled(!this.listAddable(customMap).isEmpty());
        this.remove.setEnabled(this.section != Section.INFO && this.section != Section.PLAYERS && this.chosen >= 0);
    }

    private @NotNull String describeItem(@NotNull CustomMapData customMap, @NotNull Section shown, int index) {
        TriggerValues values = this.window.getValues();

        return switch (shown) {
            case INFO -> this.texts.get(TriggerText.SECTION_INFO);
            case PLAYERS -> values.getSlotName(customMap.getPlayers().get(index).getSlotIndex());
            case FORCES -> customMap.getForces().get(index).getName().get(this.getLanguage());
            case VARIABLES -> customMap.getVariables().get(index).getName();
            case COUNTERS -> this.texts.format(TriggerText.COUNTER_ENTRY, index + 1, customMap.getCounters().get(index).getVariable().getName());
            case NAMED_UNITS -> customMap.getNamedUnits().get(index).getName();
            case TEXTS -> Objects.requireNonNullElse(customMap.getTexts().get(index).getKey(), "");
        };
    }

    private @NotNull List<@NotNull Section> listAddable(@NotNull CustomMapData customMap) {
        List<Section> addable = new ArrayList<>();

        for (Section shown : Section.values()) {
            if (this.canAdd(customMap, shown)) {
                addable.add(shown);
            }
        }

        return addable;
    }

    private boolean canAdd(@NotNull CustomMapData customMap, @NotNull Section shown) {
        return switch (shown) {
            case INFO, PLAYERS -> false;
            case FORCES -> customMap.getForces().size() < CustomMapEdits.MAXIMUM_FORCES;
            case COUNTERS -> !customMap.getVariables().isEmpty();
            case NAMED_UNITS -> !this.getUnitTypes().isEmpty();
            case VARIABLES, TEXTS -> true;
        };
    }

    private void chooseRow(int row) {
        if (row < 0 || row >= this.rows.size()) {
            return;
        }

        Row chosenRow = this.rows.get(row);
        CustomMapData customMap = this.findCustomMap();
        boolean any = customMap != null && this.countItems(customMap, chosenRow.section) > 0;

        this.section = chosenRow.section;
        this.chosen  = chosenRow.index >= 0 ? chosenRow.index : any ? 0 : -1;

        this.refresh();
    }

    private void place() {
        float width = this.getWidth();
        float height = this.getHeight();
        float padding = this.skin.getPadding();
        float listWidth = Math.clamp(width * LIST_SHARE, this.skin.of(LIST_MINIMUM), this.skin.of(LIST_MAXIMUM));
        float button = this.skin.getRowHeight() + this.skin.of(BUTTON_EXTRA_HEIGHT);
        float row = this.skin.getRowHeight();

        if (this.findCustomMap() == null) {
            float noteWidth = Math.min(width - 2 * padding, this.skin.measure(this.usage.getText()) + this.skin.of(NOTE_EXTRA_WIDTH));

            this.usage.setBounds((width - noteWidth) / 2, height / 2 - row - button / 2, noteWidth, row);
            this.makeCustom.setBounds((width - this.makeCustom.getPreferredWidth()) / 2, height / 2, this.makeCustom.getPreferredWidth(), button);

            return;
        }

        this.list.setBounds(padding, padding, listWidth - padding, height - 3 * padding - button);
        this.add.setBounds(padding, height - padding - button, button, button);
        this.remove.setBounds(padding + button + this.skin.getGap(), height - padding - button, button, button);

        float left = listWidth + 2 * padding;
        float fieldsWidth = Math.min(width - left - padding, this.skin.of(FIELDS_MAXIMUM));
        float fieldsHeight = Math.min(this.fields.getPreferredHeight(), height - 2 * padding - 2 * row);

        this.fields.setBounds(left, padding, fieldsWidth, fieldsHeight);
        this.usage.setBounds(left, padding + fieldsHeight + this.skin.getGap(), width - left - padding, row);
        this.problem.setBounds(left, padding + fieldsHeight + this.skin.getGap() + row, width - left - padding, row);
    }

    /**
     * Called after the bounds changed: lays out the list, its buttons and the fields.
     */
    @Override
    protected void onBoundsChanged() {
        this.place();
    }

    /**
     * Draws the widget itself, without its children: the line between the list and the fields.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        if (this.findCustomMap() != null) {
            float listWidth = Math.clamp(this.getWidth() * LIST_SHARE, this.skin.of(LIST_MINIMUM), this.skin.of(LIST_MAXIMUM));

            this.skin.drawLineDown(canvas, x + listWidth + this.skin.getPadding() * LIST_LINE_SHARE, y, this.getHeight());
        }
    }


    private void refreshFields(@NotNull CustomMapData customMap) {
        this.fields.clear();
        this.usage.setText("");

        if (this.section != Section.INFO && this.chosen < 0) {
            this.fields.addHeading(this.texts.get(this.section.title));

            return;
        }

        switch (this.section) {
            case INFO -> this.addInfoFields(customMap);
            case PLAYERS -> this.addPlayerFields(customMap, customMap.getPlayers().get(this.chosen));
            case FORCES -> this.addForceFields(customMap.getForces().get(this.chosen));
            case VARIABLES -> this.addVariableFields(customMap, customMap.getVariables().get(this.chosen));
            case COUNTERS -> this.addCounterFields(customMap, customMap.getCounters().get(this.chosen));
            case NAMED_UNITS -> this.addNamedUnitFields(customMap.getNamedUnits().get(this.chosen));
            case TEXTS -> this.addTextFields(customMap.getTexts().get(this.chosen));
        }
    }

    private void change(@NotNull UnaryOperator<@NotNull CustomMapData> change) {
        EditorMap map = this.getMap();

        this.window.getHost().change(() -> {
            CustomMapData customMap = map.getCustomMap();

            if (customMap != null) {
                map.setCustomMap(change.apply(customMap));
            }
        });
        this.window.refresh();
    }

    private void changeMap(@NotNull Runnable change) {
        this.window.getHost().change(change);
        this.window.refresh();
    }

    private void showUsage(TriggerReferences.@NotNull Target target, @NotNull String name) {
        List<TriggerUsage> usages = this.references.findUsages(this.getMap(), target, name);
        String places = TriggerUsage.describe(usages, this.texts);

        this.usage.setText(usages.isEmpty() ? this.texts.get(TriggerText.NOT_USED) : this.texts.format(TriggerText.USES, places));
    }

    /**
     * Adds the English and the Korean field of a text; an empty field shows the hint.
     */
    private void addTextPair(@Nullable MapText text, @NotNull String hint, @NotNull TextChange change) {
        String key = text != null ? text.getKey() : null;
        String englishText = text != null ? text.get(MapText.DEFAULT_LANGUAGE) : "";
        String koreanText = text != null ? text.getTranslations().getOrDefault(KOREAN, "") : "";
        EditorTextField english = this.fields.addText(this.texts.get(TriggerText.LABEL_ENGLISH), englishText,
                                                      typed -> change.apply(CustomMapEdits.createText(key, MapText.DEFAULT_LANGUAGE, typed, text)));
        EditorTextField korean = this.fields.addText(this.texts.get(TriggerText.LABEL_KOREAN), koreanText,
                                                     typed -> change.apply(CustomMapEdits.createText(key, KOREAN, typed, text)));

        english.setHint(hint);
        korean.setHint(hint);
    }

    /**
     * Changes a name text of a player, a force or the map: a text under a key changes in the table of texts, so that all that name it follow.
     */
    private void changeNameText(@NotNull MapText text, @NotNull UnaryOperator<@NotNull CustomMapData> inPlace) {
        String key = text.getKey();

        if (key != null) {
            this.change(customMap -> CustomMapEdits.setText(customMap, key, text));
        } else {
            this.change(inPlace);
        }
    }

    private void addInfoFields(@NotNull CustomMapData customMap) {
        MapInfo info = customMap.getInfo();

        this.fields.addHeading(this.texts.get(TriggerText.LABEL_DESCRIPTION));
        this.addTextPair(info.getDescription(), "", typed -> this.changeNameText(typed, data -> CustomMapEdits.setInfo(data, new MapInfo(
                info.getMode(), isBlank(typed) ? null : typed, info.getAuthor(), info.isEconomyShown()))));
        this.fields.addText(this.texts.get(TriggerText.LABEL_AUTHOR), info.getAuthor(), typed -> this.change(
                data -> CustomMapEdits.setInfo(data, new MapInfo(info.getMode(), info.getDescription(), typed.strip(), info.isEconomyShown()))));
        this.fields.addCheck(this.texts.get(TriggerText.LABEL_ECONOMY), this.texts.get(TriggerText.ECONOMY_SHOWN), info.isEconomyShown(),
                             checked -> this.change(data -> CustomMapEdits.setInfo(data, new MapInfo(info.getMode(), info.getDescription(),
                                                                                                     info.getAuthor(), checked))));
    }

    private void addPlayerFields(@NotNull CustomMapData customMap, @NotNull MapPlayer player) {
        TriggerValues values = this.window.getValues();
        List<Faction> factions = this.getShared().getGames().getPlayableFactions();
        List<MapForce> forces = customMap.getForces();
        List<String> controllerNames = List.of(this.texts.get(TriggerText.CONTROLLER_HUMAN),
                                               this.texts.get(TriggerText.CONTROLLER_HUMAN_OR_COMPUTER),
                                               this.texts.get(TriggerText.CONTROLLER_COMPUTER));
        List<String> factionNames = new ArrayList<>(List.of(this.texts.get(TriggerText.FACTION_ANY)));
        List<String> forceNames = new ArrayList<>(List.of(this.texts.get(TriggerText.FORCE_NONE)));
        PlayerDraft draft = new PlayerDraft(player);
        boolean rules = player.getStartResources() == MapPlayer.RULES_START_RESOURCES;
        String slotName = values.getSlotName(player.getSlotIndex());

        factions.forEach(faction -> factionNames.add(this.getShared().getTexts().getName(faction)));
        forces.forEach(force -> forceNames.add(force.getName().get(this.getLanguage())));

        this.fields.addHeading(slotName);
        this.addTextPair(player.getName(), slotName, typed -> this.changeNameText(typed, data -> CustomMapEdits.setPlayer(
                data, draft.withName(isBlank(typed) ? null : typed))));
        this.fields.addChoice(this.texts.get(TriggerText.LABEL_CONTROLLER), controllerNames, CONTROLLERS.indexOf(player.getController()),
                              chosen -> this.changePlayer(draft.withController(CONTROLLERS.get(chosen))));
        this.fields.addChoice(this.texts.get(TriggerText.LABEL_FACTION), factionNames, findPlace(factions, player.getFaction()) + 1,
                              chosen -> this.changePlayer(draft.withFaction(chosen > 0 ? factions.get(chosen - 1) : null)));
        this.fields.addChoice(this.texts.get(TriggerText.LABEL_FORCE), forceNames, findPlace(forces, player.getForce()) + 1,
                              chosen -> this.changePlayer(draft.withForce(chosen > 0 ? forces.get(chosen - 1) : null)));
        this.fields.addCheck(this.texts.get(TriggerText.LABEL_START_RESOURCES), this.texts.get(TriggerText.RULES_AMOUNT), rules,
                             checked -> this.changePlayer(draft.withStartResources(checked ? MapPlayer.RULES_START_RESOURCES : 0)));

        if (!rules) {
            this.fields.addNumber(this.texts.get(TriggerText.LABEL_AMOUNT), player.getStartResources(), 0, MAXIMUM_START,
                                  amount -> this.changePlayer(draft.withStartResources(amount)));
        }

        this.fields.addCheck(this.texts.get(TriggerText.LABEL_START_UNITS), "", player.hasStartUnits(),
                             checked -> this.changePlayer(draft.withStartUnits(checked)));
    }

    private void changePlayer(@NotNull MapPlayer player) {
        this.change(data -> CustomMapEdits.setPlayer(data, player));
    }

    private void addForceFields(@NotNull MapForce force) {
        this.fields.addHeading(force.getName().get(this.getLanguage()));
        this.addTextPair(force.getName(), "", typed -> this.changeNameText(typed, data -> CustomMapEdits.setForce(
                data, new MapForce(force.getNumber(), typed, force.isAlliedVictory(), force.isSharedVision()))));
        this.fields.addCheck(this.texts.get(TriggerText.LABEL_ALLIED_VICTORY), "", force.isAlliedVictory(), checked -> this.change(
                data -> CustomMapEdits.setForce(data, new MapForce(force.getNumber(), force.getName(), checked, force.isSharedVision()))));
        this.fields.addCheck(this.texts.get(TriggerText.LABEL_SHARED_VISION), "", force.isSharedVision(), checked -> this.change(
                data -> CustomMapEdits.setForce(data, new MapForce(force.getNumber(), force.getName(), force.isAlliedVictory(), checked))));
        this.showUsage(TriggerReferences.Target.FORCE, Integer.toString(force.getNumber()));
    }

    private void addVariableFields(@NotNull CustomMapData customMap, @NotNull TriggerVariable variable) {
        String name = variable.getName();
        List<String> scopeNames = List.of(this.texts.get(TriggerText.SCOPE_GAME), this.texts.get(TriggerText.SCOPE_PLAYER));

        this.fields.addHeading(this.texts.get(TriggerText.SECTION_VARIABLES));
        this.addNameField(name, TriggerReferences.Target.VARIABLE);
        this.fields.addChoice(this.texts.get(TriggerText.LABEL_SCOPE), scopeNames, SCOPES.indexOf(variable.getScope()), chosen -> this.changeVariable(
                name, new TriggerVariable(name, SCOPES.get(chosen), variable.getStartValue())));
        this.fields.addNumber(this.texts.get(TriggerText.LABEL_START), variable.getStartValue(), -MAXIMUM_START, MAXIMUM_START,
                              start -> this.changeVariable(name, new TriggerVariable(name, variable.getScope(), start)));

        if (variable.getScope() == TriggerVariableScope.GAME) {
            this.fields.addCheck(this.texts.get(TriggerText.LABEL_CARRIED), "", customMap.isCarried(variable),
                                 checked -> this.change(data -> CustomMapEdits.setCarried(data, name, checked)));
        }

        this.showUsage(TriggerReferences.Target.VARIABLE, name);
    }

    private void changeVariable(@NotNull String name, @NotNull TriggerVariable variable) {
        EditorMap map = this.getMap();

        this.changeMap(() -> {
            CustomMapData customMap = map.getCustomMap();

            if (customMap != null) {
                map.setCustomMap(CustomMapEdits.setVariable(customMap, name, variable));
                this.references.removeVariablePlayers(map);
            }
        });
    }

    private void addCounterFields(@NotNull CustomMapData customMap, @NotNull EventCounter counter) {
        TriggerValues values = this.window.getValues();
        List<TriggerVariable> variables = customMap.getVariables();
        List<String> variableNames = new ArrayList<>();
        List<EventCounter.Event> events = List.of(EventCounter.Event.values());
        List<String> eventNames = new ArrayList<>();
        List<UnitType> unitTypes = this.getUnitTypes();
        List<String> unitNames = new ArrayList<>(List.of(this.texts.get(TriggerText.ANY_UNIT)));
        List<String> slotNames = new ArrayList<>(List.of(this.texts.get(TriggerText.ANY_PLAYER)));
        List<String> locationNames = new ArrayList<>(List.of(this.texts.get(TriggerText.NO_LOCATION)));
        CounterDraft draft = new CounterDraft(counter);
        int index = this.chosen;

        variables.forEach(variable -> variableNames.add(variable.getName()));
        events.forEach(event -> eventNames.add(this.texts.get(TriggerText.valueOf("EVENT_" + event.name()))));
        unitTypes.forEach(type -> unitNames.add(this.getShared().getTexts().getName(type)));
        this.getMap().getLocations().forEach(location -> locationNames.add(location.getName()));

        for (int slot = 0; slot < this.getMap().getNeutralSlot(); slot++) {
            slotNames.add(values.getSlotName(slot));
        }

        int variable = Math.max(0, variableNames.indexOf(counter.getVariable().getName()));
        int location = Math.max(0, locationNames.indexOf(counter.getLocation()));

        this.fields.addHeading(this.texts.format(TriggerText.COUNTER_ENTRY, index + 1, counter.getVariable().getName()));
        this.fields.addChoice(this.texts.get(TriggerText.LABEL_VARIABLE), variableNames, variable,
                              chosen -> this.changeCounter(index, draft.withVariable(variables.get(chosen))));
        this.fields.addChoice(this.texts.get(TriggerText.LABEL_EVENT), eventNames, events.indexOf(counter.getEvent()),
                              chosen -> this.changeCounter(index, draft.withEvent(events.get(chosen))));
        this.fields.addChoice(this.texts.get(TriggerText.LABEL_UNIT_TYPE), unitNames, findPlace(unitTypes, counter.getUnitType()) + 1,
                              chosen -> this.changeCounter(index, draft.withUnitType(chosen > 0 ? unitTypes.get(chosen - 1) : null)));
        this.fields.addChoice(this.texts.get(TriggerText.LABEL_SLOT), slotNames, counter.getSlotIndex() + 1,
                              chosen -> this.changeCounter(index, draft.withSlot(chosen - 1)));
        this.fields.addChoice(this.texts.get(TriggerText.LABEL_LOCATION), locationNames, location,
                              chosen -> this.changeCounter(index, draft.withLocation(chosen > 0 ? locationNames.get(chosen) : null)));
    }

    private void changeCounter(int index, @NotNull EventCounter counter) {
        this.change(data -> CustomMapEdits.setCounter(data, index, counter));
    }

    private void addNamedUnitFields(@NotNull NamedUnit unit) {
        TriggerValues values = this.window.getValues();
        List<UnitType> unitTypes = this.getUnitTypes();
        List<String> unitNames = new ArrayList<>();
        List<String> slotNames = new ArrayList<>();
        UnitDraft draft = new UnitDraft(unit);

        unitTypes.forEach(type -> unitNames.add(this.getShared().getTexts().getName(type)));

        for (int slot = 0; slot <= this.getMap().getNeutralSlot(); slot++) {
            slotNames.add(values.getSlotName(slot));
        }

        this.fields.addHeading(this.texts.get(TriggerText.SECTION_NAMED_UNITS));
        this.addNameField(unit.getName(), TriggerReferences.Target.NAMED_UNIT);
        this.fields.addChoice(this.texts.get(TriggerText.LABEL_UNIT_TYPE), unitNames, Math.max(0, findPlace(unitTypes, unit.getType())),
                              chosen -> this.changeUnit(unit, draft.withType(unitTypes.get(chosen))));
        this.fields.addChoice(this.texts.get(TriggerText.LABEL_SLOT), slotNames, Math.min(unit.getSlotIndex(), slotNames.size() - 1),
                              chosen -> this.changeUnit(unit, draft.withSlot(chosen)));
        this.fields.addNumber(this.texts.get(TriggerText.LABEL_X), unit.getX(), 0, MAXIMUM_COORDINATE, x -> this.changeUnit(unit, draft.withX(x)));
        this.fields.addNumber(this.texts.get(TriggerText.LABEL_Y), unit.getY(), 0, MAXIMUM_COORDINATE, y -> this.changeUnit(unit, draft.withY(y)));
        this.fields.addNumber(this.texts.get(TriggerText.LABEL_HEALTH), unit.getHealth(), 1, NamedUnit.FULL_HEALTH,
                              health -> this.changeUnit(unit, draft.withHealth(health)));
        this.fields.addCheck(this.texts.get(TriggerText.LABEL_INVINCIBLE), "", unit.isInvincible(),
                             checked -> this.changeUnit(unit, draft.withInvincible(checked)));
        this.showUsage(TriggerReferences.Target.NAMED_UNIT, unit.getName());
    }

    private void changeUnit(@NotNull NamedUnit old, @NotNull NamedUnit unit) {
        this.change(data -> CustomMapEdits.setNamedUnit(data, old.getName(), unit));
    }

    private void addTextFields(@NotNull MapText text) {
        String key = Objects.requireNonNullElse(text.getKey(), "");

        this.fields.addHeading(this.texts.get(TriggerText.SECTION_TEXTS));
        this.addNameField(key, TriggerReferences.Target.TEXT);
        this.addTextPair(text, "", typed -> this.change(data -> CustomMapEdits.setText(data, key, typed)));
        this.showUsage(TriggerReferences.Target.TEXT, key);
    }

    /**
     * Adds the name field of a declaration that triggers name; a new name renames every reference, and an empty or taken name is refused.
     */
    private void addNameField(@NotNull String name, TriggerReferences.@NotNull Target target) {
        TriggerText label = target == TriggerReferences.Target.TEXT ? TriggerText.LABEL_KEY : TriggerText.LABEL_NAME;
        EditorTextField field = this.fields.addText(this.texts.get(label), name, typed -> {
            String next = typed.strip();
            String refused = this.checkName(target, name, next);

            if (refused != null) {
                this.problem.setText(refused);
            } else if (!next.equals(name)) {
                EditorMap map = this.getMap();

                this.changeMap(() -> this.references.rename(map, target, name, next));
            }
        });

        field.setOnEdited(typed -> {
            String refused = this.checkName(target, name, typed.strip());

            this.problem.setText(refused != null ? refused : "");
        });
    }

    private @Nullable String checkName(TriggerReferences.@NotNull Target target, @NotNull String name, @NotNull String next) {
        if (next.isEmpty()) {
            return this.texts.get(TriggerText.PROBLEM_NAME_EMPTY);
        }

        return !next.equals(name) && this.isTaken(target, next) ? this.texts.get(TriggerText.PROBLEM_NAME_TAKEN) : null;
    }

    private boolean isTaken(TriggerReferences.@NotNull Target target, @NotNull String name) {
        CustomMapData customMap = this.findCustomMap();

        if (customMap == null) {
            return false;
        }

        return switch (target) {
            case VARIABLE -> customMap.findVariable(name) != null;
            case NAMED_UNIT -> customMap.findNamedUnit(name) != null;
            case TEXT -> customMap.findText(name) != null;
            case LOCATION, FORCE -> false;
        };
    }

    private @NotNull List<@NotNull UnitType> getUnitTypes() {
        return List.copyOf(this.getShared().getContent().getSchema().getTypes(UnitType.KIND).getTypes());
    }


    private void makeCustom() {
        EditorMap map = this.getMap();

        this.changeMap(() -> map.setCustomMap(CustomMapEdits.createCustomMap(map.getNeutralSlot())));
    }

    /**
     * Shows the kinds of declarations that can be added under the add button.
     */
    private void showAddMenu() {
        CustomMapData customMap = this.findCustomMap();

        if (customMap == null) {
            return;
        }

        List<MenuItem> items = new ArrayList<>();

        for (Section shown : this.listAddable(customMap)) {
            items.add(MenuItem.of(this.texts.get(shown.added), () -> this.addItem(shown)));
        }

        this.window.showMenu(items, this.window.getX() + this.add.getLeft(), this.window.getY() + this.add.getTop() + this.add.getHeight());
    }

    private void addItem(@NotNull Section added) {
        CustomMapData customMap = this.findCustomMap();

        if (customMap == null || !this.canAdd(customMap, added)) {
            return;
        }

        int count = this.countItems(customMap, added);

        this.section = added;

        switch (added) {
            case FORCES -> this.change(data -> CustomMapEdits.addForce(data, MapText.of(this.texts.get(TriggerText.NEW_FORCE) + " " + (count + 1))));
            case VARIABLES -> {
                String name = this.findFreeName(TriggerReferences.Target.VARIABLE, this.texts.get(TriggerText.NEW_VARIABLE));

                this.change(data -> CustomMapEdits.setVariable(data, null, new TriggerVariable(name, TriggerVariableScope.GAME, 0)));
            }
            case COUNTERS -> this.change(data -> CustomMapEdits.setCounter(data, -1, new EventCounter(
                    data.getVariables().getFirst(), EventCounter.Event.values()[0], null, EventCounter.ANY_SLOT, null)));
            case NAMED_UNITS -> {
                String name = this.findFreeName(TriggerReferences.Target.NAMED_UNIT, this.texts.get(TriggerText.NEW_UNIT));

                this.change(data -> CustomMapEdits.setNamedUnit(data, null, new NamedUnit(name, this.getUnitTypes().getFirst(), 0, 0, 0,
                                                                                          NamedUnit.FULL_HEALTH, false)));
            }
            case TEXTS -> {
                String key = this.findFreeName(TriggerReferences.Target.TEXT, this.texts.get(TriggerText.NEW_TEXT));

                this.change(data -> CustomMapEdits.setText(data, null, new MapText(key, Map.of(MapText.DEFAULT_LANGUAGE, key))));
            }
            case INFO, PLAYERS -> {
                return;
            }
        }

        this.chosen = count;
        this.window.refresh();
    }

    private @NotNull String findFreeName(TriggerReferences.@NotNull Target target, @NotNull String base) {
        String name = base;

        for (int number = 2; this.isTaken(target, name); number++) {
            name = base + "-" + number;
        }

        return name;
    }

    private void removeItem() {
        CustomMapData customMap = this.findCustomMap();

        if (customMap == null || this.chosen < 0) {
            return;
        }

        int index = this.chosen;
        TriggerReferences.Target target = switch (this.section) {
            case FORCES -> TriggerReferences.Target.FORCE;
            case VARIABLES -> TriggerReferences.Target.VARIABLE;
            case NAMED_UNITS -> TriggerReferences.Target.NAMED_UNIT;
            case TEXTS -> TriggerReferences.Target.TEXT;
            case INFO, PLAYERS, COUNTERS -> null;
        };
        String name = switch (this.section) {
            case FORCES -> Integer.toString(customMap.getForces().get(index).getNumber());
            case VARIABLES -> customMap.getVariables().get(index).getName();
            case NAMED_UNITS -> customMap.getNamedUnits().get(index).getName();
            case TEXTS -> Objects.requireNonNullElse(customMap.getTexts().get(index).getKey(), "");
            case INFO, PLAYERS, COUNTERS -> "";
        };

        if (target != null && target != TriggerReferences.Target.FORCE) {
            List<TriggerUsage> usages = this.references.findUsages(this.getMap(), target, name);

            if (!usages.isEmpty()) {
                this.problem.setText(this.texts.format(TriggerText.PROBLEM_IN_USE, TriggerUsage.describe(usages, this.texts)));

                return;
            }
        }

        EditorMap map = this.getMap();

        switch (this.section) {
            case FORCES -> this.changeMap(() -> this.references.removeForce(map, customMap.getForces().get(index).getNumber()));
            case VARIABLES -> this.change(data -> CustomMapEdits.removeVariable(data, name));
            case COUNTERS -> this.change(data -> CustomMapEdits.removeCounter(data, index));
            case NAMED_UNITS -> this.change(data -> CustomMapEdits.removeNamedUnit(data, name));
            case TEXTS -> this.change(data -> CustomMapEdits.removeText(data, name));
            case INFO, PLAYERS -> {
                return;
            }
        }
    }
}
