package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.fogofwarlabs.sc4j.base.text.TranslatedText;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * Names the fixed texts of the trigger window by their key in its translation table ({@link TriggerTexts}):
 * {@code smogfront/text/triggers.properties} in English and one file per other language. A text with {@code {0}}, {@code {1}}, ... placeholders
 * takes values through {@link TriggerTexts#format}. Each constant's comment gives its English text.
 */
public enum TriggerText implements TranslatedText {
    /**
     * {@code Triggers}.
     */
    PAGE_TRIGGERS,
    /**
     * {@code Scenario}.
     */
    PAGE_SCENARIO,
    /**
     * {@code Search}.
     */
    SEARCH,
    /**
     * {@code New}.
     */
    NEW_TRIGGER,
    /**
     * {@code Duplicate}.
     */
    DUPLICATE,
    /**
     * {@code Remove}.
     */
    REMOVE,
    /**
     * {@code Up}.
     */
    MOVE_UP,
    /**
     * {@code Down}.
     */
    MOVE_DOWN,
    /**
     * {@code Off}.
     */
    SWITCH_OFF,
    /**
     * {@code On}.
     */
    SWITCH_ON,
    /**
     * {@code Undo}.
     */
    UNDO,
    /**
     * {@code Redo}.
     */
    REDO,
    /**
     * {@code Close}.
     */
    CLOSE,
    /**
     * {@code Players}.
     */
    HEADING_PLAYERS,
    /**
     * {@code Conditions}.
     */
    HEADING_CONDITIONS,
    /**
     * {@code Actions}.
     */
    HEADING_ACTIONS,
    /**
     * {@code Add condition}.
     */
    ADD_CONDITION,
    /**
     * {@code Add action}.
     */
    ADD_ACTION,
    /**
     * {@code Add}.
     */
    ADD_TYPE,
    /**
     * {@code No triggers.}.
     */
    NO_TRIGGERS,
    /**
     * {@code No conditions: it runs at the start.}.
     */
    NO_CONDITIONS,
    /**
     * {@code No actions.}.
     */
    NO_ACTIONS,
    /**
     * {@code Nothing found.}.
     */
    NO_MATCHES,
    /**
     * {@code Choose a trigger.}.
     */
    NOTHING_CHOSEN,
    /**
     * {@code Trigger {0}}.
     */
    TRIGGER_NUMBER,
    /**
     * {@code off}.
     */
    TRIGGER_OFF,
    /**
     * {@code Group}.
     */
    GROUP,
    /**
     * {@code No group}.
     */
    NO_GROUP,
    /**
     * {@code Remove}.
     */
    PART_REMOVE,
    /**
     * {@code Duplicate}.
     */
    PART_DUPLICATE,
    /**
     * {@code Up}.
     */
    PART_UP,
    /**
     * {@code Down}.
     */
    PART_DOWN,
    /**
     * {@code Pick on map}.
     */
    PICK_ON_MAP,
    /**
     * {@code Apply}.
     */
    APPLY,
    /**
     * {@code Cancel}.
     */
    CANCEL,
    /**
     * {@code seconds}.
     */
    SECONDS,
    /**
     * {@code Off: the game does not run this trigger.}.
     */
    OFF_NOTE,
    /**
     * {@code Group:}.
     */
    LABEL_GROUP,
    /**
     * {@code Find a type}.
     */
    FIND_TYPE,
    /**
     * {@code Typed text}.
     */
    TYPED_TEXT,
    /**
     * {@code Map texts}.
     */
    MAP_TEXTS,
    /**
     * {@code All players}.
     */
    ALL_PLAYERS,
    /**
     * {@code A melee map has no scenario data. Set the mode to custom in the map properties.}.
     */
    MELEE_MAP,
    /**
     * {@code Map}.
     */
    SECTION_INFO,
    /**
     * {@code Players}.
     */
    SECTION_PLAYERS,
    /**
     * {@code Forces}.
     */
    SECTION_FORCES,
    /**
     * {@code Variables}.
     */
    SECTION_VARIABLES,
    /**
     * {@code Counters}.
     */
    SECTION_COUNTERS,
    /**
     * {@code Named units}.
     */
    SECTION_NAMED_UNITS,
    /**
     * {@code Texts}.
     */
    SECTION_TEXTS,
    /**
     * {@code Add}.
     */
    ADD_ITEM,
    /**
     * {@code {0}: {1}}.
     */
    CHECK_TRIGGER,
    /**
     * {@code No room for {0} at {1}.}
     */
    CHECK_NO_ROOM,
    /**
     * {@code {0} has no start and no units.}
     */
    CHECK_PLAYER_EMPTY,
    /**
     * {@code No trigger ends the game.}
     */
    CHECK_NO_END,
    /**
     * {@code No trigger gives victory.}
     */
    CHECK_NO_VICTORY,
    /**
     * {@code Unused location: {0}}
     */
    CHECK_UNUSED_LOCATION,
    /**
     * {@code Unused variable: {0}}
     */
    CHECK_UNUSED_VARIABLE,
    /**
     * {@code Economy}.
     */
    LABEL_ECONOMY,
    /**
     * {@code Resources and notices}.
     */
    ECONOMY_SHOWN,
    /**
     * {@code Force}.
     */
    ADD_FORCE,
    /**
     * {@code Variable}.
     */
    ADD_VARIABLE,
    /**
     * {@code Counter}.
     */
    ADD_COUNTER,
    /**
     * {@code Named unit}.
     */
    ADD_NAMED_UNIT,
    /**
     * {@code Text}.
     */
    ADD_TEXT,
    /**
     * {@code Remove}.
     */
    REMOVE_ITEM,
    /**
     * {@code Name}.
     */
    LABEL_NAME,
    /**
     * {@code Key}.
     */
    LABEL_KEY,
    /**
     * {@code English}.
     */
    LABEL_ENGLISH,
    /**
     * {@code Korean}.
     */
    LABEL_KOREAN,
    /**
     * {@code Description}.
     */
    LABEL_DESCRIPTION,
    /**
     * {@code Amount}.
     */
    LABEL_AMOUNT,
    /**
     * {@code Author}.
     */
    LABEL_AUTHOR,
    /**
     * {@code Played by}.
     */
    LABEL_CONTROLLER,
    /**
     * {@code Faction}.
     */
    LABEL_FACTION,
    /**
     * {@code Force}.
     */
    LABEL_FORCE,
    /**
     * {@code Start alloy}.
     */
    LABEL_START_RESOURCES,
    /**
     * {@code Start units}.
     */
    LABEL_START_UNITS,
    /**
     * {@code Allied victory}.
     */
    LABEL_ALLIED_VICTORY,
    /**
     * {@code Shared vision}.
     */
    LABEL_SHARED_VISION,
    /**
     * {@code Scope}.
     */
    LABEL_SCOPE,
    /**
     * {@code Start value}.
     */
    LABEL_START,
    /**
     * {@code Carry to the next mission}.
     */
    LABEL_CARRIED,
    /**
     * {@code Variable}.
     */
    LABEL_VARIABLE,
    /**
     * {@code Counts}.
     */
    LABEL_EVENT,
    /**
     * {@code Unit}.
     */
    LABEL_UNIT_TYPE,
    /**
     * {@code Player}.
     */
    LABEL_SLOT,
    /**
     * {@code Location}.
     */
    LABEL_LOCATION,
    /**
     * {@code X}.
     */
    LABEL_X,
    /**
     * {@code Y}.
     */
    LABEL_Y,
    /**
     * {@code Health}.
     */
    LABEL_HEALTH,
    /**
     * {@code Invincible}.
     */
    LABEL_INVINCIBLE,
    /**
     * {@code Person}.
     */
    CONTROLLER_HUMAN,
    /**
     * {@code Person or computer}.
     */
    CONTROLLER_HUMAN_OR_COMPUTER,
    /**
     * {@code Computer}.
     */
    CONTROLLER_COMPUTER,
    /**
     * {@code Chosen by the player}.
     */
    FACTION_ANY,
    /**
     * {@code No force}.
     */
    FORCE_NONE,
    /**
     * {@code Whole game}.
     */
    SCOPE_GAME,
    /**
     * {@code Each player}.
     */
    SCOPE_PLAYER,
    /**
     * {@code Deaths}.
     */
    EVENT_DEATHS,
    /**
     * {@code Kills}.
     */
    EVENT_KILLS,
    /**
     * {@code Entries into the location}.
     */
    EVENT_ENTRIES,
    /**
     * {@code Buildings made}.
     */
    EVENT_CONSTRUCTIONS,
    /**
     * {@code Research done}.
     */
    EVENT_RESEARCH,
    /**
     * {@code Any unit}.
     */
    ANY_UNIT,
    /**
     * {@code Any player}.
     */
    ANY_PLAYER,
    /**
     * {@code No location}.
     */
    NO_LOCATION,
    /**
     * {@code Rules amount}.
     */
    RULES_AMOUNT,
    /**
     * {@code variable}.
     */
    NEW_VARIABLE,
    /**
     * {@code text}.
     */
    NEW_TEXT,
    /**
     * {@code unit}.
     */
    NEW_UNIT,
    /**
     * {@code Force}.
     */
    NEW_FORCE,
    /**
     * {@code {0}: {1}}.
     */
    COUNTER_ENTRY,
    /**
     * {@code Add scenario data}.
     */
    MAKE_CUSTOM,
    /**
     * {@code No trigger uses it.}.
     */
    NOT_USED,
    /**
     * {@code Used in {0}.}.
     */
    USES,
    /**
     * {@code Needs a value.}.
     */
    PROBLEM_REQUIRED,
    /**
     * {@code There is no location {0}.}.
     */
    PROBLEM_LOCATION,
    /**
     * {@code There is no variable {0}.}.
     */
    PROBLEM_VARIABLE,
    /**
     * {@code There is no named unit {0}.}.
     */
    PROBLEM_NAMED_UNIT,
    /**
     * {@code There is no text {0}.}.
     */
    PROBLEM_TEXT,
    /**
     * {@code Unknown {0}.}.
     */
    PROBLEM_CONTENT,
    /**
     * {@code There is no player {0}.}.
     */
    PROBLEM_PLAYER,
    /**
     * {@code There is no force {0}.}.
     */
    PROBLEM_FORCE,
    /**
     * {@code Cannot be below 0.}.
     */
    PROBLEM_NEGATIVE,
    /**
     * {@code Needs a whole number.}.
     */
    PROBLEM_WHOLE_NUMBER,
    /**
     * {@code Needs seconds in steps of 0.05, such as 2.5.}.
     */
    PROBLEM_SECONDS,
    /**
     * {@code Unknown choice {0}.}.
     */
    PROBLEM_CHOICE,
    /**
     * {@code Unknown type {0}.}.
     */
    PROBLEM_TYPE,
    /**
     * {@code It has no actions.}.
     */
    PROBLEM_NO_ACTIONS,
    /**
     * {@code Needs a name.}.
     */
    PROBLEM_NAME_EMPTY,
    /**
     * {@code The name is taken.}.
     */
    PROBLEM_NAME_TAKEN,
    /**
     * {@code In use: {0}.}.
     */
    PROBLEM_IN_USE,
    /**
     * {@code trigger {0}}.
     */
    USED_IN_TRIGGER,
    /**
     * {@code counter {0}}.
     */
    USED_IN_COUNTER,
    /**
     * {@code player {0}}.
     */
    USED_IN_PLAYER,
    /**
     * {@code force {0}}.
     */
    USED_IN_FORCE,
    /**
     * {@code briefing}.
     */
    USED_IN_BRIEFING,
    /**
     * {@code current player}.
     */
    VALUE_CURRENT,
    /**
     * {@code all players}.
     */
    VALUE_ALL,
    /**
     * {@code allies}.
     */
    VALUE_ALLIES,
    /**
     * {@code enemies}.
     */
    VALUE_ENEMIES,
    /**
     * {@code neutral}.
     */
    VALUE_NEUTRAL,
    /**
     * {@code Player {0}}.
     */
    VALUE_PLAYER,
    /**
     * {@code Force {0}}.
     */
    VALUE_FORCE,
    /**
     * {@code units}.
     */
    VALUE_ANY_UNIT,
    /**
     * {@code none}.
     */
    VALUE_NONE,
    /**
     * {@code empty}.
     */
    VALUE_EMPTY,
    /**
     * {@code yes}.
     */
    VALUE_TRUE,
    /**
     * {@code no}.
     */
    VALUE_FALSE,
    /**
     * {@code all players}.
     */
    VALUE_TRIGGER_ALL;

    private final @NotNull String translationKey;

    TriggerText() {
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
