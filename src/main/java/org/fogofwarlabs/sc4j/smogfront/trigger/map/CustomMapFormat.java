package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.base.json.JsonObjectReader;
import org.fogofwarlabs.sc4j.base.json.JsonWriterUtils;
import org.fogofwarlabs.sc4j.engine.content.property.PropertyReadContext;
import org.fogofwarlabs.sc4j.engine.content.registry.ContentSchema;
import org.fogofwarlabs.sc4j.engine.content.type.*;
import org.fogofwarlabs.sc4j.engine.map.MapModel;
import org.fogofwarlabs.sc4j.engine.map.format.json.*;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.engine.terrain.TerrainGrid;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Reads and writes Smogfront map files: the engine map format ({@link JsonMapLoader}, {@link JsonMapWriter}) with the game's own sections
 * and the sections of a custom map ({@link CustomMapData}), whose triggers use the types of a {@link TriggerTypeRegistry}.
 * <p>
 * The custom map sections are:
 * <ul>
 *     <li>{@value #INFO}: {@code mode} ({@code "melee"} or {@code "custom"}, default {@code "custom"}), {@code description} (text),
 *     {@code author} and {@code economy} ({@code false} hides the resources, the supply and the notices of finished work; default
 *     {@code true}). A map without it is a melee map and has no other custom map section.</li>
 *     <li>{@value #TEXTS}: an object of the declared texts by key; a text is one text or an object of one text per language. A text field
 *     names a declared text as {@code "@key"}.</li>
 *     <li>{@value #FORCES}: an array of forces, numbered from {@code 1}: {@code name} (text), {@code alliedVictory} and {@code sharedVision}
 *     (default {@code true}).</li>
 *     <li>{@value #PLAYERS}: an array of player slots: {@code slot}, {@code controller} ({@code "human"}, {@code "human-or-computer"} or
 *     {@code "computer"}), {@code faction} (content id, missing to let the person choose), {@code force} (number), {@code name} (text),
 *     {@code startResources} (alloy, missing for the rules' amount) and {@code startUnits} (default {@code true}).</li>
 *     <li>{@value #CARRIED}: an array of the names of the variables whose values go on to the next mission of a campaign, variables of the
 *     game.</li>
 *     <li>{@value #COUNTERS}: an array of event counters: {@code variable}, {@code event} ({@code "deaths"}, {@code "kills"},
 *     {@code "entries"}, {@code "constructions"}, {@code "research"}), {@code unitType}, {@code slot} and {@code location} (needed by
 *     entries).</li>
 *     <li>{@value #NAMED_UNITS}: an array of named units: {@code name}, {@code type}, {@code slot}, {@code x}, {@code y}, {@code health}
 *     (percent, default {@code 100}) and {@code invincible} (default {@code false}).</li>
 *     <li>{@value #BRIEFING}: an array of the steps shown before the game: {@code text} (text), {@code portrait} (the key of a picture of the
 *     pack, such as {@code "ui/portrait-seren"}), {@code speaker} (text), {@code sound} (content id) and {@code objectives} (array of texts,
 *     the lines the step adds to the objectives).</li>
 * </ul>
 * The variables of the counters and of {@value #CARRIED} are the variables of the engine field {@code variables}.
 * <p>
 * A trigger of any map with {@code "off": true} ({@value #OFF}) is switched off: the engine never reads it and the game never runs it. The map
 * keeps it as {@link OffTriggers} with its position, and writing the map puts it back in its place in the trigger list.
 */
public final class CustomMapFormat {
    /**
     * The section of the map info.
     */
    public static final @NotNull String INFO = "info";
    /**
     * The section of the declared texts.
     */
    public static final @NotNull String TEXTS = "texts";
    /**
     * The section of the forces.
     */
    public static final @NotNull String FORCES = "forces";
    /**
     * The section of the player slots.
     */
    public static final @NotNull String PLAYERS = "players";
    /**
     * The section of the carried variables.
     */
    public static final @NotNull String CARRIED = "carried";
    /**
     * The section of the event counters.
     */
    public static final @NotNull String COUNTERS = "counters";
    /**
     * The section of the named units.
     */
    public static final @NotNull String NAMED_UNITS = "namedUnits";
    /**
     * The section of the briefing.
     */
    public static final @NotNull String BRIEFING = "briefing";

    /**
     * The field of a trigger object that switches the trigger off when it is {@code true}.
     */
    public static final @NotNull String OFF = "off";

    private static final @NotNull String ECONOMY = "economy";

    private static final @NotNull String PORTRAIT = "portrait";
    private static final @NotNull String SPEAKER = "speaker";
    private static final @NotNull String TEXT = "text";
    private static final @NotNull String SOUND = "sound";
    private static final @NotNull String OBJECTIVES = "objectives";

    private static final @NotNull String VARIABLES = "variables";
    private static final @NotNull String TRIGGERS = "triggers";

    private static final @NotNull String OFF_SECTION = "triggersOff";
    private static final @NotNull String OFF_POSITION = "at";
    private static final @NotNull String OFF_TRIGGER = "trigger";

    private static final int LINE_WIDTH = 150;

    private static final @NotNull List<@NotNull String> DECLARATION_SECTIONS = List.of(TEXTS, FORCES, PLAYERS,
                                                                                       CARRIED, COUNTERS,
                                                                                       NAMED_UNITS, BRIEFING);

    /**
     * Reads the custom map sections of a map file that name no variable.
     *
     * @param root  the map object
     * @param types the content types of the map's content
     * @return the declarations, or {@code null} if the map has no {@value #INFO} section
     * @throws IOException if a section is invalid, or a custom map section other than {@value #INFO} is present without it
     */
    private static CustomMapData.@Nullable Builder readDeclarations(@NotNull JsonObjectReader root,
                                                                    @NotNull PropertyReadContext types) throws IOException {
        JsonObjectReader info = root.findObject(INFO);

        if (info == null) {
            List<?> variables = root.findArray(VARIABLES);

            for (String section : DECLARATION_SECTIONS) {
                if (root.has(section)) {
                    throw Exceptions.newIOException("{0}: a custom map section needs the {1} section.", root.getLocation(section), INFO);
                }
            }

            if (variables != null && !variables.isEmpty()) {
                throw Exceptions.newIOException("{0}: the variables of a map need the {1} section.", root.getLocation(VARIABLES), INFO);
            }

            return null;
        }

        CustomMapData.Builder declarations = new CustomMapData.Builder();

        readTexts(root, declarations);
        readForces(root, declarations);
        readPlayers(root, types, declarations);
        readNamedUnits(root, types, declarations);
        readBriefing(root, types, declarations);

        String modeName = info.findText("mode");
        MapMode mode = modeName != null ? MapMode.find(modeName) : MapMode.CUSTOM;

        if (mode == null) {
            throw Exceptions.newIOException("{0}: unknown mode {1}.", info.getLocation("mode"), modeName);
        }

        Object description = info.get("description");
        MapText readDescription = description != null ? MapTextUtils.read(description, info.getLocation("description"), declarations::findText)
                                                      : null;
        String author = info.findText("author") != null ? info.getText("author") : "";

        declarations.setInfo(new MapInfo(mode, readDescription, author, info.getBoolean(ECONOMY, true)));

        return declarations;
    }

    private static void readTexts(@NotNull JsonObjectReader root, CustomMapData.@NotNull Builder declarations) throws IOException {
        JsonObjectReader texts = root.findObject(TEXTS);

        if (texts == null) {
            return;
        }

        for (Object name : texts.getNames()) {
            String key = String.valueOf(name);

            declarations.addText(MapTextUtils.readTranslations(key, texts.get(key), texts.getLocation(key)));
        }
    }

    private static void readForces(@NotNull JsonObjectReader root, CustomMapData.@NotNull Builder declarations) throws IOException {
        List<?> forces = root.findArray(FORCES);

        for (int index = 0; forces != null && index < forces.size(); index++) {
            JsonObjectReader force = JsonObjectReader.of(forces.get(index), JsonObjectReader.getElementLocation(root.getLocation(FORCES), index));

            declarations.addForce(new MapForce(index + 1, MapTextUtils.read(force.get("name"), force.getLocation("name"), declarations::findText),
                                               force.getBoolean("alliedVictory", true), force.getBoolean("sharedVision", true)));
        }
    }

    private static void readPlayers(@NotNull JsonObjectReader root, @NotNull PropertyReadContext types,
                                    CustomMapData.@NotNull Builder declarations) throws IOException {
        List<?> players = root.findArray(PLAYERS);

        for (int index = 0; players != null && index < players.size(); index++) {
            JsonObjectReader player = JsonObjectReader.of(players.get(index), JsonObjectReader.getElementLocation(root.getLocation(PLAYERS), index));
            String controllerName = player.getText("controller");
            MapPlayerController controller = MapPlayerController.find(controllerName);
            String factionId = player.findText("faction");
            int forceNumber = player.getInt("force", 0);
            MapForce force = forceNumber != 0 ? declarations.findForce(forceNumber) : null;
            int slot = player.getInt("slot");

            if (controller == null) {
                throw Exceptions.newIOException("{0}: unknown controller {1}.", player.getLocation("controller"), controllerName);
            }

            if (forceNumber != 0 && force == null) {
                throw Exceptions.newIOException("{0}: the map has no force {1}.", player.getLocation("force"), forceNumber);
            }

            if (slot < 0 || declarations.findPlayer(slot) != null) {
                throw Exceptions.newIOException("{0}: invalid or repeated slot {1}.", player.getLocation("slot"), slot);
            }

            Faction faction = factionId != null ? types.resolve(Faction.KIND, factionId, player.getLocation("faction")) : null;
            Object name = player.get("name");

            declarations.addPlayer(new MapPlayer(slot, controller, faction, force,
                                                 name != null ? MapTextUtils.read(name, player.getLocation("name"), declarations::findText) : null,
                                                 player.getInt("startResources", MapPlayer.RULES_START_RESOURCES),
                                                 player.getBoolean("startUnits", true)));
        }
    }

    /**
     * Reads the custom map sections that name variables, against the variables of the engine fields.
     */
    private static void readVariableDeclarations(@NotNull JsonObjectReader root, @NotNull StandardMapData standard,
                                                 @NotNull PropertyReadContext types, CustomMapData.@NotNull Builder declarations) throws IOException {
        List<?> carried = root.findArray(CARRIED);

        standard.getVariables().forEach(declarations::addVariable);

        for (int index = 0; carried != null && index < carried.size(); index++) {
            String location = JsonObjectReader.getElementLocation(root.getLocation(CARRIED), index);
            TriggerVariable variable = declarations.findVariable(String.valueOf(carried.get(index)));

            if (variable == null) {
                throw Exceptions.newIOException("{0}: unknown variable {1}.", location, carried.get(index));
            }

            try {
                declarations.addCarriedVariable(variable);
            } catch (IllegalArgumentException exception) {
                throw Exceptions.newIOException(exception, "{0}: the variable {1} is held for each player or is carried twice.", location, variable);
            }
        }

        readCounters(root, standard, types, declarations);
    }

    private static void readCounters(@NotNull JsonObjectReader root, @NotNull StandardMapData standard,
                                     @NotNull PropertyReadContext types, CustomMapData.@NotNull Builder declarations) throws IOException {
        List<?> counters = root.findArray(COUNTERS);

        for (int index = 0; counters != null && index < counters.size(); index++) {
            String counterLocation = JsonObjectReader.getElementLocation(root.getLocation(COUNTERS), index);
            JsonObjectReader counter = JsonObjectReader.of(counters.get(index), counterLocation);
            String variableName = counter.getText("variable");
            TriggerVariable variable = declarations.findVariable(variableName);
            String eventName = counter.getText("event");
            EventCounter.Event event = EventCounter.Event.find(eventName);
            String unitTypeId = counter.findText("unitType");
            String location = counter.findText("location");

            if (variable == null) {
                throw Exceptions.newIOException("{0}: unknown variable {1}.", counter.getLocation("variable"), variableName);
            }

            if (event == null) {
                throw Exceptions.newIOException("{0}: unknown event {1}.", counter.getLocation("event"), eventName);
            }

            if (event == EventCounter.Event.ENTRIES && (location == null || standard.findLocation(location) == null)) {
                throw Exceptions.newIOException("{0}: missing or unknown location {1}.", counter.getLocation("location"), location);
            }

            UnitType unitType = unitTypeId != null ? types.resolve(UnitType.KIND, unitTypeId, counter.getLocation("unitType")) : null;

            declarations.addCounter(new EventCounter(variable, event, unitType, counter.getInt("slot", EventCounter.ANY_SLOT), location));
        }
    }

    private static void readNamedUnits(@NotNull JsonObjectReader root, @NotNull PropertyReadContext types,
                                       CustomMapData.@NotNull Builder declarations) throws IOException {
        List<?> units = root.findArray(NAMED_UNITS);

        for (int index = 0; units != null && index < units.size(); index++) {
            JsonObjectReader unit = JsonObjectReader.of(units.get(index), JsonObjectReader.getElementLocation(root.getLocation(NAMED_UNITS), index));
            String name = unit.getText("name");

            if (declarations.findNamedUnit(name) != null) {
                throw Exceptions.newIOException("{0}: the unit name {1} is declared twice.", unit.getLocation("name"), name);
            }

            declarations.addNamedUnit(new NamedUnit(name, types.resolve(UnitType.KIND, unit.getText("type"), unit.getLocation("type")),
                                                    unit.getInt("slot"), unit.getInt("x"), unit.getInt("y"),
                                                    unit.getInt("health", NamedUnit.FULL_HEALTH), unit.getBoolean("invincible", false)));
        }
    }

    private static void readBriefing(@NotNull JsonObjectReader root, @NotNull PropertyReadContext types,
                                     CustomMapData.@NotNull Builder declarations) throws IOException {
        List<?> elements = root.findArray(BRIEFING);
        List<BriefingStep> steps = new ArrayList<>();

        for (int index = 0; elements != null && index < elements.size(); index++) {
            JsonObjectReader step = JsonObjectReader.of(elements.get(index), JsonObjectReader.getElementLocation(root.getLocation(BRIEFING), index));
            List<?> objectives = step.findArray(OBJECTIVES);
            List<MapText> lines = new ArrayList<>();
            Object speaker = step.get(SPEAKER);
            String portrait = step.findText(PORTRAIT);
            String sound = step.findText(SOUND);

            for (int line = 0; objectives != null && line < objectives.size(); line++) {
                lines.add(MapTextUtils.read(objectives.get(line), JsonObjectReader.getElementLocation(step.getLocation(OBJECTIVES), line),
                                            declarations::findText));
            }

            steps.add(new BriefingStep(readPicture(portrait, step.getLocation(PORTRAIT)),
                                       speaker != null ? MapTextUtils.read(speaker, step.getLocation(SPEAKER), declarations::findText) : null,
                                       MapTextUtils.read(step.get(TEXT), step.getLocation(TEXT), declarations::findText),
                                       sound != null ? types.resolve(SoundType.KIND, sound, step.getLocation(SOUND)) : null, lines));
        }

        declarations.setBriefing(new MapBriefing(steps));
    }

    /**
     * Reads the resource key of a picture of the pack.
     *
     * @param name     the name of the picture, or {@code null} for none
     * @param location the place of the name in the file
     * @return the key, or {@code null} for no name
     * @throws IOException if the name is no key
     */
    static @Nullable ResourceKey readPicture(@Nullable String name, @NotNull String location) throws IOException {
        if (name == null) {
            return null;
        }

        try {
            return ResourceKey.of(name);
        } catch (IllegalArgumentException exception) {
            throw Exceptions.newIOException(exception, "{0}: invalid picture {1}.", location, name);
        }
    }

    /**
     * Reads nothing: the sections are read with the {@value #INFO} section.
     */
    private static void skip(@NotNull Object value, @NotNull String location, @NotNull TerrainGrid terrain,
                             MapModel.@NotNull Builder map, @NotNull PropertyReadContext types) {
    }

    private static @Nullable CustomMapData findData(@NotNull MapModel map) {
        return map.find(CustomMapData.KEY);
    }

    private static @Nullable Object writeInfo(@NotNull MapModel map) {
        CustomMapData data = findData(map);

        if (data == null) {
            return null;
        }

        Map<String, Object> info = new LinkedHashMap<>();
        MapText description = data.getInfo().getDescription();

        info.put("mode", data.getInfo().getMode().getMapName());

        if (description != null) {
            info.put("description", MapTextUtils.write(description));
        }

        if (!data.getInfo().getAuthor().isEmpty()) {
            info.put("author", data.getInfo().getAuthor());
        }

        if (!data.getInfo().isEconomyShown()) {
            info.put(ECONOMY, false);
        }

        return info;
    }

    private static @Nullable Object writeTexts(@NotNull MapModel map) {
        CustomMapData data = findData(map);

        if (data == null || data.getTexts().isEmpty()) {
            return null;
        }

        Map<String, Object> texts = new LinkedHashMap<>();

        for (MapText text : data.getTexts()) {
            texts.put(String.valueOf(text.getKey()), MapTextUtils.writeTranslations(text));
        }

        return texts;
    }

    private static @Nullable Object writeForces(@NotNull MapModel map) {
        CustomMapData data = findData(map);

        if (data == null || data.getForces().isEmpty()) {
            return null;
        }

        List<Object> forces = new ArrayList<>();

        for (MapForce force : data.getForces()) {
            Map<String, Object> object = new LinkedHashMap<>();

            object.put("name", MapTextUtils.write(force.getName()));
            object.put("alliedVictory", force.isAlliedVictory());
            object.put("sharedVision", force.isSharedVision());
            forces.add(object);
        }

        return forces;
    }

    private static @Nullable Object writePlayers(@NotNull MapModel map) {
        CustomMapData data = findData(map);

        if (data == null || data.getPlayers().isEmpty()) {
            return null;
        }

        List<Object> players = new ArrayList<>();

        for (MapPlayer player : data.getPlayers()) {
            Map<String, Object> object = new LinkedHashMap<>();
            Faction faction = player.getFaction();
            MapForce force = player.getForce();
            MapText name = player.getName();

            object.put("slot", player.getSlotIndex());
            object.put("controller", player.getController().getMapName());

            if (faction != null) {
                object.put("faction", faction.getId().toString());
            }

            if (force != null) {
                object.put("force", force.getNumber());
            }

            if (name != null) {
                object.put("name", MapTextUtils.write(name));
            }

            if (player.getStartResources() != MapPlayer.RULES_START_RESOURCES) {
                object.put("startResources", player.getStartResources());
            }

            object.put("startUnits", player.hasStartUnits());
            players.add(object);
        }

        return players;
    }

    private static @Nullable Object writeCarried(@NotNull MapModel map) {
        CustomMapData data = findData(map);

        if (data == null || data.getCarriedVariables().isEmpty()) {
            return null;
        }

        return data.getCarriedVariables().stream().map(TriggerVariable::getName).toList();
    }

    private static @Nullable Object writeCounters(@NotNull MapModel map) {
        CustomMapData data = findData(map);

        if (data == null || data.getCounters().isEmpty()) {
            return null;
        }

        List<Object> counters = new ArrayList<>();

        for (EventCounter counter : data.getCounters()) {
            Map<String, Object> object = new LinkedHashMap<>();
            UnitType unitType = counter.getUnitType();

            object.put("variable", counter.getVariable().getName());
            object.put("event", counter.getEvent().getMapName());

            if (unitType != null) {
                object.put("unitType", unitType.getId().toString());
            }

            if (counter.getSlotIndex() != EventCounter.ANY_SLOT) {
                object.put("slot", counter.getSlotIndex());
            }

            if (counter.getLocation() != null) {
                object.put("location", counter.getLocation());
            }

            counters.add(object);
        }

        return counters;
    }

    private static @Nullable Object writeNamedUnits(@NotNull MapModel map) {
        CustomMapData data = findData(map);

        if (data == null || data.getNamedUnits().isEmpty()) {
            return null;
        }

        List<Object> units = new ArrayList<>();

        for (NamedUnit unit : data.getNamedUnits()) {
            Map<String, Object> object = new LinkedHashMap<>();

            object.put("name", unit.getName());
            object.put("type", unit.getType().getId().toString());
            object.put("slot", unit.getSlotIndex());
            object.put("x", unit.getX());
            object.put("y", unit.getY());

            if (unit.getHealth() != NamedUnit.FULL_HEALTH) {
                object.put("health", unit.getHealth());
            }

            if (unit.isInvincible()) {
                object.put("invincible", true);
            }

            units.add(object);
        }

        return units;
    }

    private static @Nullable Object writeBriefing(@NotNull MapModel map) {
        CustomMapData data = findData(map);

        if (data == null || data.getBriefing().getSteps().isEmpty()) {
            return null;
        }

        List<Object> steps = new ArrayList<>();

        for (BriefingStep step : data.getBriefing().getSteps()) {
            Map<String, Object> object = new LinkedHashMap<>();
            ResourceKey portrait = step.getPortrait();
            MapText speaker = step.getSpeaker();
            SoundType sound = step.getSound();
            List<Object> objectives = new ArrayList<>();

            if (portrait != null) {
                object.put(PORTRAIT, portrait.getName());
            }

            if (speaker != null) {
                object.put(SPEAKER, MapTextUtils.write(speaker));
            }

            object.put(TEXT, MapTextUtils.write(step.getText()));

            if (sound != null) {
                object.put(SOUND, sound.getId().toString());
            }

            for (MapText line : step.getObjectives()) {
                objectives.add(MapTextUtils.write(line));
            }

            if (!objectives.isEmpty()) {
                object.put(OBJECTIVES, objectives);
            }

            steps.add(object);
        }

        return steps;
    }

    /**
     * Moves the switched off triggers of a map file out of its trigger list into the section of the off triggers, which the engine leaves to
     * the format.
     *
     * @return the contents unchanged if no trigger is off, else the file without its off triggers in the trigger list
     */
    private static byte @NotNull [] separateOffTriggers(@NotNull JsonObjectReader root, byte @NotNull [] contents) {
        if (!(root.get(TRIGGERS) instanceof List<?> triggers) || triggers.stream().noneMatch(CustomMapFormat::isOff)) {
            return contents;
        }

        Map<String, Object> separated = new LinkedHashMap<>();
        List<Object> running = new ArrayList<>();
        List<Object> off = new ArrayList<>();

        for (Object name : root.getNames()) {
            separated.put(String.valueOf(name), root.get(String.valueOf(name)));
        }

        for (int index = 0; index < triggers.size(); index++) {
            Object trigger = triggers.get(index);

            if (isOff(trigger)) {
                Map<String, Object> entry = new LinkedHashMap<>();

                entry.put(OFF_POSITION, index);
                entry.put(OFF_TRIGGER, trigger);
                off.add(entry);
            } else {
                running.add(trigger);
            }
        }

        separated.put(TRIGGERS, running);
        separated.put(OFF_SECTION, off);

        return JsonWriterUtils.write(separated, LINE_WIDTH).getBytes(StandardCharsets.UTF_8);
    }

    private static boolean isOff(@Nullable Object trigger) {
        return trigger instanceof Map<?, ?> object && Boolean.TRUE.equals(object.get(OFF));
    }

    /**
     * Puts the switched off triggers of a written map file back into its trigger list at their positions.
     */
    @SuppressWarnings("unchecked")
    private static byte @NotNull [] mergeOffTriggers(byte @NotNull [] written, @NotNull String location) throws IOException {
        JsonObjectReader root = JsonObjectReader.parse(written, location);
        Map<String, Object> merged = new LinkedHashMap<>();

        for (Object name : root.getNames()) {
            merged.put(String.valueOf(name), root.get(String.valueOf(name)));
        }

        List<Object> running = new ArrayList<>(root.getArray(TRIGGERS));
        List<Object> all = new ArrayList<>(running.size());
        Object section = merged.remove(OFF_SECTION);
        int next = 0;

        for (Object element : section instanceof List<?> entries ? entries : List.of()) {
            Map<String, Object> entry = (Map<String, Object>) element;
            int position = JsonObjectReader.toInt(entry.get(OFF_POSITION), location);

            while (all.size() < position && next < running.size()) {
                all.add(running.get(next++));
            }

            all.add(entry.get(OFF_TRIGGER));
        }

        all.addAll(running.subList(next, running.size()));
        merged.put(TRIGGERS, all);

        return JsonWriterUtils.write(merged, LINE_WIDTH).getBytes(StandardCharsets.UTF_8);
    }

    @SuppressWarnings("unchecked")
    private static void readOffTriggers(@NotNull Object value, @NotNull String location, @NotNull TerrainGrid terrain,
                                        MapModel.@NotNull Builder map, @NotNull PropertyReadContext types) throws IOException {
        if (!(value instanceof List<?> entries)) {
            throw Exceptions.newIOException("{0}: expected an array of switched off triggers.", location);
        }

        List<Integer> positions = new ArrayList<>(entries.size());
        List<Map<String, Object>> triggers = new ArrayList<>(entries.size());

        for (Object element : entries) {
            if (!(element instanceof Map<?, ?> entry) || !(entry.get(OFF_TRIGGER) instanceof Map<?, ?> trigger)) {
                throw Exceptions.newIOException("{0}: expected a switched off trigger with its position.", location);
            }

            positions.add(JsonObjectReader.toInt(entry.get(OFF_POSITION), location));
            triggers.add((Map<String, Object>) trigger);
        }

        if (!triggers.isEmpty()) {
            map.set(OffTriggers.KEY, new OffTriggers(positions, triggers));
        }
    }

    private static @Nullable Object writeOffTriggers(@NotNull MapModel map) {
        OffTriggers off = map.find(OffTriggers.KEY);

        if (off == null) {
            return null;
        }

        List<Object> entries = new ArrayList<>();

        for (int index = 0; index < off.getTriggers().size(); index++) {
            Map<String, Object> entry = new LinkedHashMap<>();

            entry.put(OFF_POSITION, off.getPositions().get(index));
            entry.put(OFF_TRIGGER, off.getTriggers().get(index));
            entries.add(entry);
        }

        return entries;
    }


    private final @NotNull ContentSchema schema;
    private final @NotNull TriggerTypeRegistry triggerTypes;
    private final @NotNull Consumer<JsonMapSections.@NotNull Builder> baseSections;

    private final @NotNull JsonTriggerTypes jsonTypes;
    private final @NotNull JsonMapWriter writer;

    /**
     * Creates a {@link CustomMapFormat} instance.
     *
     * @param schema       the content schema of the maps
     * @param triggerTypes the condition and action types of the maps
     * @param baseSections adds the game's own map sections, read and written beside the custom map sections
     */
    public CustomMapFormat(@NotNull ContentSchema schema, @NotNull TriggerTypeRegistry triggerTypes,
                           @NotNull Consumer<JsonMapSections.@NotNull Builder> baseSections) {
        this.schema       = schema;
        this.triggerTypes = triggerTypes;
        this.baseSections = baseSections;

        this.jsonTypes = triggerTypes.createJsonTypes();
        this.writer    = new JsonMapWriter(this.jsonTypes, this.createSections(null, null));
    }

    /**
     * @return the condition and action types of the maps
     */
    public @NotNull TriggerTypeRegistry getTriggerTypes() {
        return this.triggerTypes;
    }

    /**
     * Reads a map file.
     *
     * @param contents the map file
     * @param location the location of the file, for diagnostics
     * @return the map, with its {@link CustomMapData} if it has the {@value #INFO} section
     * @throws IOException if the file is not a valid map file
     */
    public @NotNull MapModel read(byte @NotNull [] contents, @NotNull String location) throws IOException {
        JsonObjectReader root = JsonObjectReader.parse(contents, location);
        CustomMapData.Builder declarations = readDeclarations(root, this::resolveType);
        JsonMapLoader loader = new JsonMapLoader(this.schema, this.jsonTypes, this.createSections(root, declarations));

        return loader.read(separateOffTriggers(root, contents), location);
    }

    /**
     * Writes a map file.
     *
     * @param map the map
     * @return the map file
     * @throws IOException if the map holds a condition, action or region the format cannot write
     */
    public byte @NotNull [] write(@NotNull MapModel map) throws IOException {
        byte[] written = this.writer.write(map);

        return map.find(OffTriggers.KEY) != null ? mergeOffTriggers(written, map.getName()) : written;
    }

    /**
     * Finds the content type a file names; as a method reference it is the {@link PropertyReadContext} of the maps' content.
     *
     * @param <T>      the type of the content type
     * @param kind     the kind of the content type
     * @param name     the content id
     * @param location the location of the id, for diagnostics
     * @return the content type
     * @throws IOException if the text is no content id or the content has no such type
     */
    public <T extends ContentType> @NotNull T resolveType(@NotNull ContentKind<T> kind, @NotNull String name, @NotNull String location) throws IOException {
        T type;

        try {
            type = this.schema.getTypes(kind).find(ContentId.parse(name));
        } catch (IllegalArgumentException exception) {
            throw Exceptions.newIOException(exception, "{0}: invalid {1} id {2}.", location, kind, name);
        }

        if (type == null) {
            throw Exceptions.newIOException("{0}: unknown {1} {2}.", location, kind, name);
        }

        return type;
    }

    /**
     * Creates the map sections: the game's own and the custom map sections. The reader of the {@value #INFO} section completes the declarations
     * of the file with those that name variables.
     */
    private @NotNull JsonMapSections createSections(@Nullable JsonObjectReader root, CustomMapData.@Nullable Builder declarations) {
        JsonMapSections.Builder builder = new JsonMapSections.Builder();

        this.baseSections.accept(builder);

        builder.addSection(INFO, (value, location, terrain, map, types) -> {
                   StandardMapData standard = map.find(StandardMapData.KEY);

                   if (root != null && declarations != null && standard != null) {
                       readVariableDeclarations(root, standard, types, declarations);
                       map.set(CustomMapData.KEY, declarations.build());
                   }
               }, CustomMapFormat::writeInfo)
               .addSection(TEXTS, CustomMapFormat::skip, CustomMapFormat::writeTexts)
               .addSection(FORCES, CustomMapFormat::skip, CustomMapFormat::writeForces)
               .addSection(PLAYERS, CustomMapFormat::skip, CustomMapFormat::writePlayers)
               .addSection(CARRIED, CustomMapFormat::skip, CustomMapFormat::writeCarried)
               .addSection(COUNTERS, CustomMapFormat::skip, CustomMapFormat::writeCounters)
               .addSection(NAMED_UNITS, CustomMapFormat::skip, CustomMapFormat::writeNamedUnits)
               .addSection(BRIEFING, CustomMapFormat::skip, CustomMapFormat::writeBriefing)
               .addSection(OFF_SECTION, CustomMapFormat::readOffTriggers, CustomMapFormat::writeOffTriggers);

        return builder.build();
    }
}
