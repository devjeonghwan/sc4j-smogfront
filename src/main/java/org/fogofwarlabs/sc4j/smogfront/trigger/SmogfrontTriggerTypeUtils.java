package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.content.type.ResourceKind;
import org.fogofwarlabs.sc4j.engine.content.type.SoundType;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.game.PlayerOutcome;
import org.fogofwarlabs.sc4j.engine.map.RectangleRegion;
import org.fogofwarlabs.sc4j.engine.map.format.json.*;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.engine.trigger.*;
import org.fogofwarlabs.sc4j.engine.trigger.action.CreateUnitsAction;
import org.fogofwarlabs.sc4j.engine.trigger.action.DisplayTextAction;
import org.fogofwarlabs.sc4j.engine.trigger.action.OutcomeAction;
import org.fogofwarlabs.sc4j.engine.trigger.action.UnitAction;
import org.fogofwarlabs.sc4j.smogfront.cheat.MapReveal;
import org.fogofwarlabs.sc4j.smogfront.computer.ComputerLevel;
import org.fogofwarlabs.sc4j.smogfront.trigger.action.*;
import org.fogofwarlabs.sc4j.smogfront.trigger.condition.*;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Creates the registry of the condition and action types of Smogfront maps ({@link TriggerTypeRegistry}): the engine's standard types, with
 * victory, defeat and draw settling the players the map controls, display-message taking map texts, and the types of custom maps.
 */
public final class SmogfrontTriggerTypeUtils {
    private static final @NotNull String PLAYER = "player";
    private static final @NotNull String AMOUNT = "amount";
    private static final @NotNull String COMPARISON = "comparison";
    private static final @NotNull String LOCATION = "location";
    private static final @NotNull String TEXT = "text";
    private static final @NotNull String VARIABLE = "variable";
    private static final @NotNull String UNIT = "unit";
    private static final @NotNull String UNIT_TYPE = "unitType";
    private static final @NotNull String TIMER = "timer";
    private static final @NotNull String LEVEL = "level";

    private static final @NotNull List<@NotNull TriggerField> UNIT_FILTER = List.of(
            TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"),
            TriggerField.optional(UNIT_TYPE, TriggerField.Kind.UNIT_TYPE, null),
            TriggerField.optional("unitTag", TriggerField.Kind.UNIT_TAG, null),
            TriggerField.optional(LOCATION, TriggerField.Kind.LOCATION, null)
    );

    private static final @NotNull String[] OPERATIONS = {"set", "add", "subtract"};
    private static final @NotNull String[] SOURCES = {"variable", "resource", "kills", "deaths"};
    private static final @NotNull String[] PROPERTIES = {"health", "energy", "invincible", "speed", "passing"};
    private static final @NotNull String[] EFFECTS = {"explosion-small", "explosion-large", "dust", "smoke", "sparks"};
    private static final @NotNull String[] LEVELS = Stream.of(ComputerLevel.values()).map(ComputerLevel::getName).toArray(String[]::new);
    private static final @NotNull String[] MARKS = {"warning", "shell", "danger", "safe", "held"};

    private static final int DEFAULT_PERCENT = 100;
    private static final int DEFAULT_MARK_DURATION = 20;
    private static final int DEFAULT_TRANSMISSION_DURATION = 80;

    /**
     * Creates the registry of every condition and action type of Smogfront maps, in the order an editor lists them.
     *
     * @return the registry
     */
    public static @NotNull TriggerTypeRegistry createRegistry() {
        TriggerTypeRegistry.Builder builder = new TriggerTypeRegistry.Builder();

        addEngineConditions(builder);
        addConditions(builder);
        addOutcomeActions(builder);
        addEngineActions(builder);
        addActions(builder);
        addPresentationActions(builder);

        return builder.build();
    }

    private static void addEngineConditions(TriggerTypeRegistry.@NotNull Builder builder) {
        addEngineCondition(builder, "always", List.of());
        addEngineCondition(builder, "never", List.of());
        addEngineCondition(builder, "elapsed-ticks", List.of(TriggerField.optional(COMPARISON, TriggerField.Kind.COMPARISON, "at-least"),
                                                             TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 0)));
        addEngineCondition(builder, "unit-count", withFilter(TriggerField.optional(COMPARISON, TriggerField.Kind.COMPARISON, "at-least"),
                                                             TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 0)));
        addEngineCondition(builder, "opponents-defeated", List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current")));
        addEngineCondition(builder, "timer", List.of(TriggerField.optional(TIMER, TriggerField.Kind.TIMER, 0),
                                                     TriggerField.optional(COMPARISON, TriggerField.Kind.COMPARISON, "at-least"),
                                                     TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 0)));
        addEngineCondition(builder, "resource-amount", List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"),
                                                               TriggerField.required("resourceKind", TriggerField.Kind.RESOURCE_KIND),
                                                               TriggerField.optional(COMPARISON, TriggerField.Kind.COMPARISON, "at-least"),
                                                               TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 0)));
        addEngineCondition(builder, "variable", List.of(TriggerField.required(VARIABLE, TriggerField.Kind.VARIABLE),
                                                        TriggerField.optional(PLAYER, TriggerField.Kind.VARIABLE_PLAYER, "current"),
                                                        TriggerField.optional(COMPARISON, TriggerField.Kind.COMPARISON, "at-least"),
                                                        TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 0)));
    }

    private static void addConditions(TriggerTypeRegistry.@NotNull Builder builder) {
        List<TriggerField> variableRank = List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "all"),
                                                  TriggerField.required(VARIABLE, TriggerField.Kind.VARIABLE));

        builder.addCondition("switch", List.of(TriggerField.required(VARIABLE, TriggerField.Kind.VARIABLE),
                                               TriggerField.optional(PLAYER, TriggerField.Kind.VARIABLE_PLAYER, "current"),
                                               TriggerField.choice("state", "set", "set", "cleared")),
                             SmogfrontTriggerTypeUtils::readSwitch, SmogfrontTriggerTypeUtils::writeSwitch);
        builder.addCondition("controller", List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"),
                                                   TriggerField.choice("controller", "human", "human", "computer")),
                             fields -> new ControllerCondition(fields.getEngineFields().getPlayer(PLAYER),
                                                               fields.getChoice("controller", "human", "computer") == 1),
                             SmogfrontTriggerTypeUtils::writeController);
        builder.addCondition("variable-most", variableRank, fields -> readVariableRank(fields, true),
                             (condition, fields) -> writeVariableRank(condition, true, fields));
        builder.addCondition("variable-least", variableRank, fields -> readVariableRank(fields, false),
                             (condition, fields) -> writeVariableRank(condition, false, fields));
        builder.addCondition("unit-count-most", withRankFields(), fields -> readRank(fields, true), SmogfrontTriggerTypeUtils::writeRankMost);
        builder.addCondition("unit-count-least", withRankFields(), fields -> readRank(fields, false), SmogfrontTriggerTypeUtils::writeRankLeast);
        builder.addCondition("visible-unit-count", List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "enemies"),
                                                           TriggerField.optional(UNIT_TYPE, TriggerField.Kind.UNIT_TYPE, null),
                                                           TriggerField.optional("unitTag", TriggerField.Kind.UNIT_TAG, null),
                                                           TriggerField.optional(LOCATION, TriggerField.Kind.LOCATION, null),
                                                           TriggerField.optional(COMPARISON, TriggerField.Kind.COMPARISON, "at-least"),
                                                           TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 0)),
                             fields -> new VisibleUnitCountCondition(fields.getUnitFilter(PlayerSelector.ENEMIES),
                                                                     fields.getEngineFields().getComparison(COMPARISON),
                                                                     fields.getEngineFields().getInt(AMOUNT, 0)),
                             SmogfrontTriggerTypeUtils::writeVisibleUnitCount);
        builder.addCondition("kills", withTallyFields(), fields -> readTally(fields, true), SmogfrontTriggerTypeUtils::writeKills);
        builder.addCondition("deaths", withTallyFields(), fields -> readTally(fields, false), SmogfrontTriggerTypeUtils::writeDeaths);
        builder.addCondition("smog-level", List.of(TriggerField.required(LOCATION, TriggerField.Kind.LOCATION),
                                                   TriggerField.optional(COMPARISON, TriggerField.Kind.COMPARISON, "at-least"),
                                                   TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 0)),
                             fields -> new SmogLevelCondition(fields.getEngineFields().requireRegion(LOCATION),
                                                              fields.getEngineFields().getComparison(COMPARISON),
                                                              fields.getEngineFields().getInt(AMOUNT, 0)),
                             SmogfrontTriggerTypeUtils::writeSmogLevel);
        builder.addCondition("difficulty", List.of(TriggerField.optional(COMPARISON, TriggerField.Kind.COMPARISON, "at-least"),
                                                   TriggerField.choice(LEVEL, ComputerLevel.NORMAL.getName(), LEVELS)),
                             fields -> new DifficultyCondition(fields.getEngineFields().getComparison(COMPARISON),
                                                               ComputerLevel.values()[fields.getChoice(LEVEL, LEVELS)]),
                             SmogfrontTriggerTypeUtils::writeDifficulty);
        builder.addCondition("owner-of", List.of(TriggerField.required(UNIT, TriggerField.Kind.NAMED_UNIT),
                                                 TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"),
                                                 TriggerField.optional(LOCATION, TriggerField.Kind.LOCATION, null)),
                             fields -> new OwnerOfCondition(fields.requireNamedUnit(UNIT), fields.getEngineFields().getPlayer(PLAYER),
                                                            fields.getEngineFields().findRegion(LOCATION)),
                             SmogfrontTriggerTypeUtils::writeOwnerOf);
        builder.addCondition("unit-health", List.of(TriggerField.required(UNIT, TriggerField.Kind.NAMED_UNIT),
                                                    TriggerField.optional(COMPARISON, TriggerField.Kind.COMPARISON, "at-least"),
                                                    TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 0)),
                             fields -> new UnitHealthCondition(fields.requireNamedUnit(UNIT), fields.getEngineFields().getComparison(COMPARISON),
                                                               fields.getEngineFields().getInt(AMOUNT, 0)),
                             SmogfrontTriggerTypeUtils::writeUnitHealth);
        builder.addCondition("countdown", List.of(TriggerField.optional(COMPARISON, TriggerField.Kind.COMPARISON, "at-least"),
                                                  TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 0)),
                             fields -> new CountdownCondition(fields.getEngineFields().getComparison(COMPARISON),
                                                              fields.getEngineFields().getInt(AMOUNT, 0)),
                             SmogfrontTriggerTypeUtils::writeCountdown);
    }

    private static void addOutcomeActions(TriggerTypeRegistry.@NotNull Builder builder) {
        List<TriggerField> player = List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"));

        builder.addAction("victory", player, fields -> new OutcomeGroupAction(fields.getEngineFields().getPlayer(PLAYER), PlayerOutcome.VICTORY),
                          (action, fields) -> writeOutcome(action, PlayerOutcome.VICTORY, fields));
        builder.addAction("defeat", player, fields -> new OutcomeGroupAction(fields.getEngineFields().getPlayer(PLAYER), PlayerOutcome.DEFEAT),
                          (action, fields) -> writeOutcome(action, PlayerOutcome.DEFEAT, fields));
        builder.addAction("draw", player, fields -> new OutcomeGroupAction(fields.getEngineFields().getPlayer(PLAYER), PlayerOutcome.DRAW),
                          (action, fields) -> writeOutcome(action, PlayerOutcome.DRAW, fields));
        builder.addAction("display-message", List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"),
                                                     TriggerField.required(TEXT, TriggerField.Kind.TEXT)),
                          fields -> new MessageAction(fields.getEngineFields().getPlayer(PLAYER), fields.requireText(TEXT)),
                          SmogfrontTriggerTypeUtils::writeMessage);
    }

    private static void addEngineActions(TriggerTypeRegistry.@NotNull Builder builder) {
        addEngineAction(builder, "set-timer", List.of(TriggerField.optional(TIMER, TriggerField.Kind.TIMER, 0),
                                                      TriggerField.choice("operation", "set", OPERATIONS),
                                                      TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 0)));
        addEngineAction(builder, "pause-timer", List.of(TriggerField.optional(TIMER, TriggerField.Kind.TIMER, 0)));
        addEngineAction(builder, "resume-timer", List.of(TriggerField.optional(TIMER, TriggerField.Kind.TIMER, 0)));
        addEngineAction(builder, "wait", List.of(TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 0)));
        addEngineAction(builder, "repeat-trigger", List.of());
        addCreateUnits(builder);
        addEngineAction(builder, "remove-units", withFilter(TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, UnitAction.ALL_UNITS)));
        addEngineAction(builder, "kill-units", withFilter(TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, UnitAction.ALL_UNITS)));
        addEngineAction(builder, "order-units", withFilter(TriggerField.required("order", TriggerField.Kind.ORDER),
                                                           TriggerField.optional("destination", TriggerField.Kind.LOCATION, null),
                                                           TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, UnitAction.ALL_UNITS)));
        addEngineAction(builder, "give-units", withFilter(TriggerField.required("targetPlayer", TriggerField.Kind.PLAYER),
                                                          TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, UnitAction.ALL_UNITS)));
        addEngineAction(builder, "move-location", withFilter(TriggerField.required("destination", TriggerField.Kind.LOCATION)));
        addEngineAction(builder, "set-relation", List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"),
                                                         TriggerField.required("otherPlayer", TriggerField.Kind.PLAYER),
                                                         TriggerField.choice("relation", "ally", "ally", "neutral", "enemy")));
        addEngineAction(builder, "set-resource", List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"),
                                                         TriggerField.required("resourceKind", TriggerField.Kind.RESOURCE_KIND),
                                                         TriggerField.choice("operation", "set", OPERATIONS),
                                                         TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 0)));
        addEngineAction(builder, "set-variable", List.of(TriggerField.required(VARIABLE, TriggerField.Kind.VARIABLE),
                                                         TriggerField.optional(PLAYER, TriggerField.Kind.VARIABLE_PLAYER, "current"),
                                                         TriggerField.choice("operation", "set", OPERATIONS),
                                                         TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 0)));
    }

    private static void addActions(TriggerTypeRegistry.@NotNull Builder builder) {
        builder.addAction("randomize-variable", List.of(TriggerField.required(VARIABLE, TriggerField.Kind.VARIABLE),
                                                        TriggerField.optional(PLAYER, TriggerField.Kind.VARIABLE_PLAYER, "current"),
                                                        TriggerField.optional("minimum", TriggerField.Kind.NUMBER, 0),
                                                        TriggerField.optional("maximum", TriggerField.Kind.NUMBER, 0)),
                          SmogfrontTriggerTypeUtils::readRandomizeVariable, SmogfrontTriggerTypeUtils::writeRandomizeVariable);
        builder.addAction("modify-units", withFilter(TriggerField.optional(UNIT, TriggerField.Kind.NAMED_UNIT, null),
                                                     TriggerField.choice("property", "health", PROPERTIES),
                                                     TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, DEFAULT_PERCENT)),
                          fields -> new ModifyUnitsAction(fields.findNamedUnit(UNIT), fields.getEngineFields().getUnitFilter(),
                                                          ModifyUnitsAction.Property.values()[fields.getChoice("property", PROPERTIES)],
                                                          fields.getEngineFields().getInt(AMOUNT, DEFAULT_PERCENT)),
                          SmogfrontTriggerTypeUtils::writeModifyUnits);
        builder.addAction("computer", List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"),
                                              TriggerField.choice("state", "on", "on", "off")),
                          fields -> new ComputerAction(fields.getEngineFields().getPlayer(PLAYER), fields.getChoice("state", "on", "off") == 0),
                          SmogfrontTriggerTypeUtils::writeComputer);
        builder.addAction("set-smog", List.of(TriggerField.required(LOCATION, TriggerField.Kind.LOCATION),
                                              TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 0),
                                              TriggerField.optional("instant", TriggerField.Kind.BOOLEAN, false)),
                          fields -> new SetSmogAction(fields.getEngineFields().requireRegion(LOCATION),
                                                      fields.getEngineFields().getInt(AMOUNT, 0),
                                                      fields.getBoolean("instant", false)),
                          SmogfrontTriggerTypeUtils::writeSetSmog);
        builder.addAction("reveal-map", List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"),
                                                TriggerField.choice("state", "on", "on", "off"),
                                                TriggerField.choice("units", "all", "all", "detected")),
                          fields -> new RevealMapAction(fields.getEngineFields().getPlayer(PLAYER), readReveal(fields)),
                          SmogfrontTriggerTypeUtils::writeRevealMap);
        builder.addAction("share-vision", List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "allies"),
                                                  TriggerField.choice("state", "on", "on", "off")),
                          fields -> new ShareVisionAction(fields.getPlayer(PLAYER, PlayerSelector.ALLIES),
                                                          fields.getChoice("state", "on", "off") == 0),
                          SmogfrontTriggerTypeUtils::writeShareVision);
        builder.addAction("pause-game", List.of(), fields -> PauseGameAction.PAUSE, (action, fields) -> action == PauseGameAction.PAUSE);
        builder.addAction("resume-game", List.of(), fields -> PauseGameAction.RESUME, (action, fields) -> action == PauseGameAction.RESUME);
        builder.addAction("set-next-mission", List.of(TriggerField.required("mission", TriggerField.Kind.TEXT)),
                          fields -> new NextMissionAction(fields.getObject().getText("mission")), SmogfrontTriggerTypeUtils::writeNextMission);
        builder.addAction("comment", List.of(TriggerField.optional(TEXT, TriggerField.Kind.TEXT, "")),
                          fields -> new CommentAction(fields.getEngineFields().getText(TEXT, "")), SmogfrontTriggerTypeUtils::writeComment);
    }

    private static void addPresentationActions(TriggerTypeRegistry.@NotNull Builder builder) {
        List<TriggerField> location = List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"),
                                              TriggerField.required(LOCATION, TriggerField.Kind.LOCATION));

        builder.addAction("objectives", List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"),
                                                TriggerField.optional(TEXT, TriggerField.Kind.TEXT, null)),
                          fields -> new ObjectivesAction(fields.getEngineFields().getPlayer(PLAYER), fields.findText(TEXT)),
                          SmogfrontTriggerTypeUtils::writeObjectives);
        builder.addAction("leaderboard", List.of(TriggerField.required("title", TriggerField.Kind.TEXT),
                                                 TriggerField.choice("source", "variable", SOURCES),
                                                 TriggerField.optional(VARIABLE, TriggerField.Kind.VARIABLE, null),
                                                 TriggerField.optional("resourceKind", TriggerField.Kind.RESOURCE_KIND, null),
                                                 TriggerField.optional(UNIT_TYPE, TriggerField.Kind.UNIT_TYPE, null),
                                                 TriggerField.optional("goal", TriggerField.Kind.NUMBER, LeaderboardAction.NO_GOAL),
                                                 TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "all")),
                          SmogfrontTriggerTypeUtils::readLeaderboard, SmogfrontTriggerTypeUtils::writeLeaderboard);
        builder.addAction("hide-leaderboard", List.of(), fields -> HidePresentationAction.LEADERBOARD,
                          (action, fields) -> action == HidePresentationAction.LEADERBOARD);
        builder.addAction("show-countdown", List.of(TriggerField.optional(TIMER, TriggerField.Kind.TIMER, 0),
                                                    TriggerField.optional("label", TriggerField.Kind.TEXT, null)),
                          fields -> new CountdownAction(fields.getTimer(TIMER), fields.findText("label")),
                          SmogfrontTriggerTypeUtils::writeCountdownAction);
        builder.addAction("hide-countdown", List.of(), fields -> HidePresentationAction.COUNTDOWN,
                          (action, fields) -> action == HidePresentationAction.COUNTDOWN);
        builder.addAction("center-view", location,
                          fields -> new ShowLocationAction(fields.getEngineFields().getPlayer(PLAYER),
                                                           fields.getEngineFields().requireRegion(LOCATION),
                                                           false),
                          (action, fields) -> writeShowLocation(action, false, fields));
        builder.addAction("minimap-ping", location,
                          fields -> new ShowLocationAction(fields.getEngineFields().getPlayer(PLAYER),
                                                           fields.getEngineFields().requireRegion(LOCATION),
                                                           true),
                          (action, fields) -> writeShowLocation(action, true, fields));
        builder.addAction("play-sound", List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"),
                                                TriggerField.required("sound", TriggerField.Kind.SOUND)),
                          fields -> new PlaySoundAction(fields.getEngineFields().getPlayer(PLAYER),
                                                        fields.getEngineFields().requireType(SoundType.KIND, "sound")),
                          SmogfrontTriggerTypeUtils::writePlaySound);
        builder.addAction("show-effect", List.of(TriggerField.required(LOCATION, TriggerField.Kind.LOCATION),
                                                 TriggerField.choice("effect", EFFECTS[0], EFFECTS),
                                                 TriggerField.optional("sound", TriggerField.Kind.SOUND, null),
                                                 TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "all")),
                          fields -> new ShowEffectAction(fields.getPlayer(PLAYER, PlayerSelector.ALL),
                                                         fields.getEngineFields().requireRegion(LOCATION),
                                                         TriggerEffect.values()[fields.getChoice("effect", EFFECTS)],
                                                         fields.getEngineFields().findType(SoundType.KIND, "sound")),
                          SmogfrontTriggerTypeUtils::writeShowEffect);
        builder.addAction("mark-ground", List.of(TriggerField.required(LOCATION, TriggerField.Kind.LOCATION),
                                                 TriggerField.choice("mark", MARKS[0], MARKS),
                                                 TriggerField.optional("duration", TriggerField.Kind.NUMBER, DEFAULT_MARK_DURATION),
                                                 TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "all")),
                          SmogfrontTriggerTypeUtils::readMarkGround, SmogfrontTriggerTypeUtils::writeMarkGround);
        builder.addAction("show-label", List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "all"),
                                                TriggerField.required(LOCATION, TriggerField.Kind.LOCATION),
                                                TriggerField.optional(TEXT, TriggerField.Kind.TEXT, null)),
                          fields -> new ShowLabelAction(fields.getPlayer(PLAYER, PlayerSelector.ALL),
                                                        fields.getEngineFields().requireRegion(LOCATION),
                                                        fields.findText(TEXT)),
                          SmogfrontTriggerTypeUtils::writeShowLabel);
        builder.addAction("select-units", UNIT_FILTER, fields -> new SelectUnitsAction(fields.getEngineFields().getUnitFilter()),
                          SmogfrontTriggerTypeUtils::writeSelectUnits);
        builder.addAction("transmission", List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"),
                                                  TriggerField.optional("portrait", TriggerField.Kind.UNIT_TYPE, null),
                                                  TriggerField.optional("picture", TriggerField.Kind.TEXT, null),
                                                  TriggerField.optional("speaker", TriggerField.Kind.TEXT, null),
                                                  TriggerField.required(TEXT, TriggerField.Kind.TEXT),
                                                  TriggerField.optional("sound", TriggerField.Kind.SOUND, null),
                                                  TriggerField.optional("duration", TriggerField.Kind.NUMBER, DEFAULT_TRANSMISSION_DURATION),
                                                  TriggerField.optional("wait", TriggerField.Kind.BOOLEAN, true)),
                          fields -> new TransmissionAction(fields.getEngineFields().getPlayer(PLAYER),
                                                           fields.getEngineFields().findType(UnitType.KIND, "portrait"),
                                                           fields.findPicture("picture"),
                                                           fields.findText("speaker"),
                                                           fields.requireText(TEXT),
                                                           fields.getEngineFields().findType(SoundType.KIND, "sound"),
                                                           fields.getEngineFields().getInt("duration", DEFAULT_TRANSMISSION_DURATION),
                                                           fields.getBoolean("wait", true)),
                          SmogfrontTriggerTypeUtils::writeTransmission);
    }

    private static void addEngineCondition(TriggerTypeRegistry.@NotNull Builder builder, @NotNull String name,
                                           @NotNull List<@NotNull TriggerField> fields) {
        JsonConditionReader reader = JsonTriggerTypes.STANDARD.findCondition(name);
        JsonConditionWriter writer = JsonTriggerTypes.STANDARD.findConditionWriter(name);

        if (reader == null || writer == null) {
            throw Exceptions.newIllegalStateException("The engine has no condition type {0}.", name);
        }

        builder.addCondition(name, fields, customFields -> reader.read(customFields.getEngineFields()), writer);
    }

    private static void addEngineAction(TriggerTypeRegistry.@NotNull Builder builder, @NotNull String name,
                                        @NotNull List<@NotNull TriggerField> fields) {
        JsonActionReader reader = JsonTriggerTypes.STANDARD.findAction(name);
        JsonActionWriter writer = JsonTriggerTypes.STANDARD.findActionWriter(name);

        if (reader == null || writer == null) {
            throw Exceptions.newIllegalStateException("The engine has no action type {0}.", name);
        }

        builder.addAction(name, fields, customFields -> reader.read(customFields.getEngineFields()), writer);
    }

    /**
     * Adds {@code create-units} as the engine reads and writes it, with the action wrapped so that units without a free place show in the log.
     */
    private static void addCreateUnits(TriggerTypeRegistry.@NotNull Builder builder) {
        String name = "create-units";
        JsonActionReader reader = JsonTriggerTypes.STANDARD.findAction(name);
        JsonActionWriter writer = JsonTriggerTypes.STANDARD.findActionWriter(name);
        List<TriggerField> fields = List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"),
                                            TriggerField.required(UNIT_TYPE, TriggerField.Kind.UNIT_TYPE),
                                            TriggerField.required(LOCATION, TriggerField.Kind.LOCATION),
                                            TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 1));

        if (reader == null || writer == null) {
            throw Exceptions.newIllegalStateException("The engine has no action type {0}.", name);
        }

        builder.addAction(name, fields, customFields -> {
            TriggerAction read = reader.read(customFields.getEngineFields());

            return read instanceof CreateUnitsAction created ? new ReportedCreateUnitsAction(created) : read;
        }, (action, actionFields) -> writer.write(action instanceof ReportedCreateUnitsAction reported ? reported.getAction() : action,
                                                  actionFields));
    }

    private static @NotNull List<@NotNull TriggerField> withFilter(@NotNull TriggerField @NotNull ... fields) {
        List<TriggerField> all = new ArrayList<>(UNIT_FILTER);

        all.addAll(List.of(fields));

        return all;
    }

    private static @NotNull List<@NotNull TriggerField> withRankFields() {
        return List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "all"),
                       TriggerField.optional(UNIT_TYPE, TriggerField.Kind.UNIT_TYPE, null),
                       TriggerField.optional("unitTag", TriggerField.Kind.UNIT_TAG, null),
                       TriggerField.optional(LOCATION, TriggerField.Kind.LOCATION, null));
    }

    private static @NotNull List<@NotNull TriggerField> withTallyFields() {
        return List.of(TriggerField.optional(PLAYER, TriggerField.Kind.PLAYER, "current"),
                       TriggerField.optional(UNIT_TYPE, TriggerField.Kind.UNIT_TYPE, null),
                       TriggerField.optional(COMPARISON, TriggerField.Kind.COMPARISON, "at-least"),
                       TriggerField.optional(AMOUNT, TriggerField.Kind.NUMBER, 0));
    }

    /**
     * Reads the players whose values of a variable are meant. Only a variable held for each player has the field.
     */
    private static @NotNull PlayerSelector readVariablePlayer(@NotNull CustomTriggerFields fields,
                                                              @NotNull TriggerVariable variable) throws IOException {
        return variable.getScope() == TriggerVariableScope.PLAYER ? fields.getEngineFields().getPlayer(PLAYER) : PlayerSelector.CURRENT;
    }

    private static @NotNull TriggerCondition readSwitch(@NotNull CustomTriggerFields fields) throws IOException {
        TriggerVariable variable = fields.getEngineFields().requireVariable(VARIABLE);

        return new SwitchCondition(variable, readVariablePlayer(fields, variable), fields.getChoice("state", "set", "cleared") == 0);
    }

    private static @NotNull TriggerAction readRandomizeVariable(@NotNull CustomTriggerFields fields) throws IOException {
        TriggerVariable variable = fields.getEngineFields().requireVariable(VARIABLE);

        return new RandomizeVariableAction(readVariablePlayer(fields, variable), variable,
                                           fields.getEngineFields().getInt("minimum", 0), fields.getEngineFields().getInt("maximum", 0));
    }

    private static @NotNull TriggerCondition readRank(@NotNull CustomTriggerFields fields, boolean most) throws IOException {
        return new UnitRankCondition(fields.getUnitFilter(PlayerSelector.ALL), most);
    }

    private static @NotNull TriggerCondition readVariableRank(@NotNull CustomTriggerFields fields, boolean most) throws IOException {
        return new VariableRankCondition(fields.getEngineFields().requireVariable(VARIABLE), fields.getPlayer(PLAYER, PlayerSelector.ALL), most);
    }

    private static @NotNull TriggerCondition readTally(@NotNull CustomTriggerFields fields, boolean kills) throws IOException {
        return new TallyCondition(kills,
                                  fields.getEngineFields().getPlayer(PLAYER), fields.getEngineFields().findType(UnitType.KIND, UNIT_TYPE),
                                  fields.getEngineFields().getComparison(COMPARISON), fields.getEngineFields().getInt(AMOUNT, 0));
    }

    private static @NotNull TriggerAction readLeaderboard(@NotNull CustomTriggerFields fields) throws IOException {
        LeaderboardAction.Source source = LeaderboardAction.Source.values()[fields.getChoice("source", SOURCES)];
        TriggerVariable variable = source == LeaderboardAction.Source.VARIABLE ? fields.getEngineFields().requireVariable(VARIABLE) : null;
        ResourceKind resourceKind = source == LeaderboardAction.Source.RESOURCE
                                    ? fields.getEngineFields().requireType(ResourceKind.KIND, "resourceKind")
                                    : null;

        return new LeaderboardAction(fields.getPlayer(PLAYER, PlayerSelector.ALL), fields.requireText("title"), source,
                                     variable, resourceKind, fields.getEngineFields().findType(UnitType.KIND, UNIT_TYPE),
                                     fields.getEngineFields().getInt("goal", LeaderboardAction.NO_GOAL));
    }

    private static @NotNull MapReveal readReveal(@NotNull CustomTriggerFields fields) throws IOException {
        boolean detected = fields.getChoice("units", "all", "detected") == 1;

        if (fields.getChoice("state", "on", "off") == 1) {
            return MapReveal.NONE;
        }

        return detected ? MapReveal.DETECTED : MapReveal.ALL;
    }

    private static @NotNull TriggerAction readMarkGround(@NotNull CustomTriggerFields fields) throws IOException {
        if (!(fields.getEngineFields().requireRegion(LOCATION) instanceof RectangleRegion region)) {
            throw Exceptions.newIOException("{0}: the location is not a rectangle.", fields.getObject().getLocation(LOCATION));
        }

        return new MarkGroundAction(fields.getPlayer(PLAYER, PlayerSelector.ALL), region,
                                    GroundMark.values()[fields.getChoice("mark", MARKS)],
                                    fields.getEngineFields().getInt("duration", DEFAULT_MARK_DURATION));
    }

    private static void setText(@NotNull JsonTriggerFieldWriter fields, @NotNull String field, @Nullable MapText text) {
        if (text != null) {
            fields.set(field, MapTextUtils.write(text));
        }
    }

    /**
     * Writes a variable, with the players whose values are meant for a variable held for each player.
     */
    private static void setVariable(@NotNull JsonTriggerFieldWriter fields, @NotNull TriggerVariable variable,
                                    @NotNull PlayerSelector player) throws IOException {
        fields.setVariable(VARIABLE, variable);

        if (variable.getScope() == TriggerVariableScope.PLAYER) {
            fields.setPlayer(PLAYER, player);
        }
    }

    private static void setUnit(@NotNull JsonTriggerFieldWriter fields, @Nullable NamedUnit unit) {
        if (unit != null) {
            fields.setText(UNIT, unit.getName());
        }
    }

    private static boolean writeSwitch(@NotNull TriggerCondition condition, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(condition instanceof SwitchCondition flag)) {
            return false;
        }

        setVariable(fields, flag.getVariable(), flag.getPlayer());
        fields.setText("state", flag.isSet() ? "set" : "cleared");

        return true;
    }

    private static boolean writeController(@NotNull TriggerCondition condition, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(condition instanceof ControllerCondition controller)) {
            return false;
        }

        fields.setPlayer(PLAYER, controller.getPlayer());
        fields.setText("controller", controller.isComputer() ? "computer" : "human");

        return true;
    }

    private static boolean writeRank(@NotNull TriggerCondition condition, boolean most, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(condition instanceof UnitRankCondition rank) || rank.isMost() != most) {
            return false;
        }

        fields.setUnitFilter(rank.getUnits());

        return true;
    }

    private static boolean writeRankMost(@NotNull TriggerCondition condition, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        return writeRank(condition, true, fields);
    }

    private static boolean writeRankLeast(@NotNull TriggerCondition condition, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        return writeRank(condition, false, fields);
    }

    private static boolean writeVariableRank(@NotNull TriggerCondition condition, boolean most,
                                             @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(condition instanceof VariableRankCondition rank) || rank.isMost() != most) {
            return false;
        }

        fields.setPlayer(PLAYER, rank.getPlayer());
        fields.setVariable(VARIABLE, rank.getVariable());

        return true;
    }

    private static boolean writeVisibleUnitCount(@NotNull TriggerCondition condition, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(condition instanceof VisibleUnitCountCondition visible)) {
            return false;
        }

        fields.setUnitFilter(visible.getUnits());
        fields.setComparison(COMPARISON, visible.getComparison());
        fields.setInt(AMOUNT, visible.getAmount());

        return true;
    }

    private static boolean writeTally(@NotNull TriggerCondition condition, boolean kills, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(condition instanceof TallyCondition tally) || tally.isKills() != kills) {
            return false;
        }

        fields.setPlayer(PLAYER, tally.getPlayer());
        fields.setType(UNIT_TYPE, tally.getUnitType());
        fields.setComparison(COMPARISON, tally.getComparison());
        fields.setInt(AMOUNT, tally.getAmount());

        return true;
    }

    private static boolean writeKills(@NotNull TriggerCondition condition, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        return writeTally(condition, true, fields);
    }

    private static boolean writeDeaths(@NotNull TriggerCondition condition, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        return writeTally(condition, false, fields);
    }

    private static boolean writeSmogLevel(@NotNull TriggerCondition condition, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(condition instanceof SmogLevelCondition smog)) {
            return false;
        }

        fields.setRegion(LOCATION, smog.getRegion());
        fields.setComparison(COMPARISON, smog.getComparison());
        fields.setInt(AMOUNT, smog.getAmount());

        return true;
    }

    private static boolean writeDifficulty(@NotNull TriggerCondition condition, @NotNull JsonTriggerFieldWriter fields) {
        if (!(condition instanceof DifficultyCondition difficulty)) {
            return false;
        }

        fields.setComparison(COMPARISON, difficulty.getComparison());
        fields.setText(LEVEL, difficulty.getLevel().getName());

        return true;
    }

    private static boolean writeOwnerOf(@NotNull TriggerCondition condition, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(condition instanceof OwnerOfCondition owner)) {
            return false;
        }

        setUnit(fields, owner.getUnit());
        fields.setPlayer(PLAYER, owner.getPlayer());
        fields.setRegion(LOCATION, owner.getRegion());

        return true;
    }

    private static boolean writeUnitHealth(@NotNull TriggerCondition condition, @NotNull JsonTriggerFieldWriter fields) {
        if (!(condition instanceof UnitHealthCondition health)) {
            return false;
        }

        setUnit(fields, health.getUnit());
        fields.setComparison(COMPARISON, health.getComparison());
        fields.setInt(AMOUNT, health.getAmount());

        return true;
    }

    private static boolean writeCountdown(@NotNull TriggerCondition condition, @NotNull JsonTriggerFieldWriter fields) {
        if (!(condition instanceof CountdownCondition countdown)) {
            return false;
        }

        fields.setComparison(COMPARISON, countdown.getComparison());
        fields.setInt(AMOUNT, countdown.getAmount());

        return true;
    }

    private static boolean writeOutcome(@NotNull TriggerAction action, @NotNull PlayerOutcome outcome,
                                        @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (action instanceof OutcomeGroupAction group && group.getOutcome() == outcome) {
            fields.setPlayer(PLAYER, group.getPlayer());

            return true;
        }

        if (action instanceof OutcomeAction single && single.getOutcome() == outcome) {
            fields.setPlayer(PLAYER, single.getPlayer());

            return true;
        }

        return false;
    }

    private static boolean writeMessage(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (action instanceof MessageAction message) {
            fields.setPlayer(PLAYER, message.getPlayer());
            setText(fields, TEXT, message.getText());

            return true;
        }

        if (action instanceof DisplayTextAction display) {
            fields.setPlayer(PLAYER, display.getPlayer());
            fields.setText(TEXT, display.getText());

            return true;
        }

        return false;
    }

    private static boolean writeRandomizeVariable(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(action instanceof RandomizeVariableAction randomize)) {
            return false;
        }

        setVariable(fields, randomize.getVariable(), randomize.getPlayer());
        fields.setInt("minimum", randomize.getMinimum());
        fields.setInt("maximum", randomize.getMaximum());

        return true;
    }

    private static boolean writeModifyUnits(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(action instanceof ModifyUnitsAction modify)) {
            return false;
        }

        fields.setUnitFilter(modify.getUnits());
        setUnit(fields, modify.getUnit());
        fields.setText("property", modify.getProperty().getMapName());
        fields.setInt(AMOUNT, modify.getAmount());

        return true;
    }

    private static boolean writeComputer(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(action instanceof ComputerAction computer)) {
            return false;
        }

        fields.setPlayer(PLAYER, computer.getPlayer());
        fields.setText("state", computer.isOn() ? "on" : "off");

        return true;
    }

    private static boolean writeSetSmog(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(action instanceof SetSmogAction smog)) {
            return false;
        }

        fields.setRegion(LOCATION, smog.getRegion());
        fields.setInt(AMOUNT, smog.getDensity());

        if (smog.isInstant()) {
            fields.set("instant", true);
        }

        return true;
    }

    private static boolean writeNextMission(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) {
        if (!(action instanceof NextMissionAction next)) {
            return false;
        }

        fields.setText("mission", next.getMission());

        return true;
    }

    private static boolean writeComment(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) {
        if (!(action instanceof CommentAction comment)) {
            return false;
        }

        fields.setText(TEXT, comment.getText());

        return true;
    }

    private static boolean writeObjectives(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(action instanceof ObjectivesAction objectives)) {
            return false;
        }

        fields.setPlayer(PLAYER, objectives.getPlayer());
        setText(fields, TEXT, objectives.getText());

        return true;
    }

    private static boolean writeLeaderboard(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(action instanceof LeaderboardAction leaderboard)) {
            return false;
        }

        TriggerVariable variable = leaderboard.getVariable();

        setText(fields, "title", leaderboard.getTitle());
        fields.setText("source", leaderboard.getSource().getMapName());

        if (variable != null) {
            fields.setVariable(VARIABLE, variable);
        }

        fields.setType("resourceKind", leaderboard.getResourceKind());
        fields.setType(UNIT_TYPE, leaderboard.getUnitType());

        if (leaderboard.getGoal() != LeaderboardAction.NO_GOAL) {
            fields.setInt("goal", leaderboard.getGoal());
        }

        if (leaderboard.getPlayer() != PlayerSelector.ALL) {
            fields.setPlayer(PLAYER, leaderboard.getPlayer());
        }

        return true;
    }

    private static boolean writeCountdownAction(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) {
        if (!(action instanceof CountdownAction countdown)) {
            return false;
        }

        fields.setInt(TIMER, countdown.getTimer());
        setText(fields, "label", countdown.getLabel());

        return true;
    }

    private static boolean writeShowLocation(@NotNull TriggerAction action, boolean ping, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(action instanceof ShowLocationAction show) || show.isPing() != ping) {
            return false;
        }

        fields.setPlayer(PLAYER, show.getPlayer());
        fields.setRegion(LOCATION, show.getRegion());

        return true;
    }

    private static boolean writePlaySound(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(action instanceof PlaySoundAction sound)) {
            return false;
        }

        fields.setPlayer(PLAYER, sound.getPlayer());
        fields.setType("sound", sound.getSound());

        return true;
    }

    private static boolean writeRevealMap(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(action instanceof RevealMapAction reveal)) {
            return false;
        }

        fields.setPlayer(PLAYER, reveal.getPlayer());
        fields.setText("state", reveal.getReveal() != MapReveal.NONE ? "on" : "off");
        fields.setText("units", reveal.getReveal() == MapReveal.DETECTED ? "detected" : "all");

        return true;
    }

    private static boolean writeShareVision(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(action instanceof ShareVisionAction share)) {
            return false;
        }

        fields.setPlayer(PLAYER, share.getPlayer());
        fields.setText("state", share.isShared() ? "on" : "off");

        return true;
    }

    private static boolean writeShowEffect(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(action instanceof ShowEffectAction show)) {
            return false;
        }

        fields.setRegion(LOCATION, show.getRegion());
        fields.setText("effect", show.getEffect().getMapName());
        fields.setType("sound", show.getSound());
        fields.setPlayer(PLAYER, show.getPlayer());

        return true;
    }

    private static boolean writeMarkGround(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(action instanceof MarkGroundAction ground)) {
            return false;
        }

        fields.setRegion(LOCATION, ground.getRegion());
        fields.setText("mark", ground.getMark().getMapName());
        fields.setInt("duration", ground.getDuration());
        fields.setPlayer(PLAYER, ground.getPlayer());

        return true;
    }

    private static boolean writeShowLabel(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(action instanceof ShowLabelAction label)) {
            return false;
        }

        fields.setPlayer(PLAYER, label.getPlayer());
        fields.setRegion(LOCATION, label.getRegion());
        setText(fields, TEXT, label.getText());

        return true;
    }

    private static boolean writeSelectUnits(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(action instanceof SelectUnitsAction select)) {
            return false;
        }

        fields.setUnitFilter(select.getUnits());

        return true;
    }

    private static boolean writeTransmission(@NotNull TriggerAction action, @NotNull JsonTriggerFieldWriter fields) throws IOException {
        if (!(action instanceof TransmissionAction transmission)) {
            return false;
        }

        ResourceKey picture = transmission.getPicture();

        fields.setPlayer(PLAYER, transmission.getPlayer());
        fields.setType("portrait", transmission.getPortrait());

        if (picture != null) {
            fields.set("picture", picture.getName());
        }

        setText(fields, "speaker", transmission.getSpeaker());
        setText(fields, TEXT, transmission.getText());
        fields.setType("sound", transmission.getSound());
        fields.setInt("duration", transmission.getDuration());

        if (!transmission.isWaiting()) {
            fields.set("wait", false);
        }

        return true;
    }

    private SmogfrontTriggerTypeUtils() {
    }
}
