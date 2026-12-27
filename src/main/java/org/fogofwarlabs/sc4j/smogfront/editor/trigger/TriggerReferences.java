package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.fogofwarlabs.sc4j.engine.map.RectangleRegion;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariable;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariableScope;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorMap;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.UnaryOperator;

/**
 * Finds and changes the references of a map to its locations, variables, named units, texts and forces: the fields of the conditions and
 * actions of its triggers whose kind names them ({@link TriggerField.Kind}), the counters, and the names of players and forces. A rename
 * changes the declaration and every reference at once; a force that is removed takes its references with it, and the forces after it move down
 * by one number in every reference.
 */
public final class TriggerReferences {
    private static final @NotNull String PLACEHOLDER_START = "{";
    private static final @NotNull String PLACEHOLDER_END = "}";
    private static final @NotNull String PLACEHOLDER_FORMAT = ":";

    /**
     * Tells what a name names.
     */
    public enum Target {
        /**
         * A location, named in fields of {@link TriggerField.Kind#LOCATION} and by counters.
         */
        LOCATION(TriggerField.Kind.LOCATION),
        /**
         * A variable, named in fields of {@link TriggerField.Kind#VARIABLE} and counted into by counters.
         */
        VARIABLE(TriggerField.Kind.VARIABLE),
        /**
         * A named unit, named in fields of {@link TriggerField.Kind#NAMED_UNIT}.
         */
        NAMED_UNIT(TriggerField.Kind.NAMED_UNIT),
        /**
         * A declared text, named as {@code "@key"} in fields of {@link TriggerField.Kind#TEXT} and by players, forces, the info and the briefing.
         */
        TEXT(TriggerField.Kind.TEXT),
        /**
         * A force by its number, named in fields of {@link TriggerField.Kind#PLAYER} and
         * {@link TriggerField.Kind#VARIABLE_PLAYER}, and by players.
         */
        FORCE(TriggerField.Kind.PLAYER, TriggerField.Kind.VARIABLE_PLAYER);

        private final @NotNull List<TriggerField.@NotNull Kind> kinds;

        Target(TriggerField.@NotNull Kind @NotNull ... kinds) {
            this.kinds = List.of(kinds);
        }


        /**
         * @return the kinds of the fields that name it
         */
        public @NotNull List<TriggerField.@NotNull Kind> getKinds() {
            return this.kinds;
        }


        /**
         * Returns the value a field of the kind holds to name a declaration.
         *
         * @param name the name of the declaration: its name, its text key, or its force number
         * @return the value in map file form
         */
        public @NotNull Object toValue(@NotNull String name) {
            return switch (this) {
                case TEXT -> MapText.KEY_PREFIX + name;
                case FORCE -> TriggerValues.createForceValue(Integer.parseInt(name));
                case LOCATION, VARIABLE, NAMED_UNIT -> name;
            };
        }
    }

    /**
     * Checks whether a condition or an action names a variable of the game.
     *
     * @param map        the map
     * @param descriptor the type of the part
     * @param part       the condition or the action
     * @return {@code true} if a field of the part names a variable of the map that holds one value for the game, {@code false} otherwise
     */
    public static boolean namesGameVariable(@NotNull EditorMap map, @NotNull TriggerTypeDescriptor descriptor, @NotNull TriggerPart part) {
        CustomMapData customMap = map.getCustomMap();

        for (TriggerField field : descriptor.getFields()) {
            if (field.getKind() == TriggerField.Kind.VARIABLE && customMap != null && part.findValue(field.getName()) instanceof String name) {
                TriggerVariable variable = customMap.findVariable(name);

                return variable != null && variable.getScope() == TriggerVariableScope.GAME;
            }
        }

        return false;
    }

    /**
     * Returns a condition or an action without the players of a variable if it names a variable of the game.
     */
    private static @NotNull TriggerPart withoutVariablePlayers(@NotNull EditorMap map, @NotNull TriggerTypeDescriptor descriptor,
                                                               @NotNull TriggerPart part) {
        TriggerPart result = part;

        for (TriggerField field : descriptor.getFields()) {
            if (field.getKind() == TriggerField.Kind.VARIABLE_PLAYER && part.findValue(field.getName()) != null &&
                namesGameVariable(map, descriptor, part)) {
                result = result.withValue(field.getName(), null);
            }
        }

        return result;
    }

    /**
     * Returns the declarations with the placeholders of a variable renamed in every declared text, in each language: {@code {name}} and
     * {@code {name:time}}.
     */
    private static @NotNull CustomMapData renamePlaceholders(@NotNull CustomMapData customMap, @NotNull String oldName, @NotNull String newName) {
        CustomMapData renamed = customMap;

        for (MapText text : customMap.getTexts()) {
            Map<String, String> translations = new LinkedHashMap<>();

            text.getTranslations().forEach((language, value) -> translations.put(language, renamePlaceholder(value, oldName, newName)));

            if (!translations.equals(text.getTranslations())) {
                renamed = CustomMapEdits.setText(renamed, text.getKey(), new MapText(text.getKey(), translations));
            }
        }

        return renamed;
    }

    /**
     * Renames the placeholders of a variable in a text a field holds in place: a text, or a text in each language; a declared text named by
     * its key stays.
     */
    private static @Nullable Object renamePlaceholders(@Nullable Object value, @NotNull String oldName, @NotNull String newName) {
        if (value instanceof String text) {
            return text.startsWith(MapText.KEY_PREFIX) ? text : renamePlaceholder(text, oldName, newName);
        }

        if (value instanceof Map<?, ?> translations) {
            Map<Object, Object> renamed = new LinkedHashMap<>();

            for (Map.Entry<?, ?> entry : translations.entrySet()) {
                Object text = entry.getValue();

                renamed.put(entry.getKey(), text instanceof String shown ? renamePlaceholder(shown, oldName, newName) : text);
            }

            return renamed;
        }

        return value;
    }

    private static @NotNull String renamePlaceholder(@NotNull String text, @NotNull String oldName, @NotNull String newName) {
        return text.replace(PLACEHOLDER_START + oldName + PLACEHOLDER_END, PLACEHOLDER_START + newName + PLACEHOLDER_END)
                   .replace(PLACEHOLDER_START + oldName + PLACEHOLDER_FORMAT, PLACEHOLDER_START + newName + PLACEHOLDER_FORMAT);
    }

    private static @NotNull CustomMapData renameCounterLocations(@NotNull CustomMapData customMap, @NotNull String oldName, @NotNull String newName) {
        CustomMapData renamed = customMap;
        List<EventCounter> counters = customMap.getCounters();

        for (int index = 0; index < counters.size(); index++) {
            EventCounter counter = counters.get(index);

            if (oldName.equals(counter.getLocation())) {
                TriggerVariable variable = renamed.getCounters().get(index).getVariable();

                renamed = CustomMapEdits.setCounter(renamed, index, new EventCounter(variable, counter.getEvent(), counter.getUnitType(),
                                                                                     counter.getSlotIndex(), newName));
            }
        }

        return renamed;
    }

    private static @NotNull List<@NotNull TriggerPart> changeParts(
            @NotNull List<@NotNull TriggerPart> parts, @NotNull List<@NotNull TriggerTypeDescriptor> descriptors,
            @NotNull BiFunction<@NotNull TriggerTypeDescriptor, @NotNull TriggerPart, @NotNull TriggerPart> change) {
        List<TriggerPart> changed = new ArrayList<>(parts.size());

        for (TriggerPart part : parts) {
            TriggerTypeDescriptor descriptor = find(descriptors, part.getType());

            changed.add(descriptor != null ? change.apply(descriptor, part) : part);
        }

        return changed;
    }

    private static @Nullable TriggerTypeDescriptor find(@NotNull List<@NotNull TriggerTypeDescriptor> descriptors, @NotNull String type) {
        for (TriggerTypeDescriptor descriptor : descriptors) {
            if (descriptor.getName().equals(type)) {
                return descriptor;
            }
        }

        return null;
    }


    private final @NotNull TriggerTypeRegistry registry;

    /**
     * Creates a {@link TriggerReferences} instance.
     *
     * @param registry the condition and action types, whose fields tell which fields name what
     */
    public TriggerReferences(@NotNull TriggerTypeRegistry registry) {
        this.registry = registry;
    }


    /**
     * Finds where a map uses a declaration, switched off triggers included.
     *
     * @param map    the map
     * @param target what the name names
     * @param name   the name of the declaration: its name, its text key, or its force number
     * @return the usages in the order of the map: triggers, counters, players, forces, info, briefing
     */
    public @NotNull List<@NotNull TriggerUsage> findUsages(@NotNull EditorMap map, @NotNull Target target, @NotNull String name) {
        List<TriggerUsage> usages = new ArrayList<>();
        Object value = target.toValue(name);
        List<Map<String, Object>> triggers = map.getTriggers();

        for (int index = 0; index < triggers.size(); index++) {
            EditorTrigger trigger = EditorTrigger.of(triggers.get(index));

            this.addUsages(usages, trigger.getConditions(), this.registry.getConditions(), target, value, index, TriggerUsage.Place.CONDITION);
            this.addUsages(usages, trigger.getActions(), this.registry.getActions(), target, value, index, TriggerUsage.Place.ACTION);
        }

        CustomMapData customMap = map.getCustomMap();

        if (customMap == null) {
            return usages;
        }

        List<EventCounter> counters = customMap.getCounters();

        for (int index = 0; index < counters.size(); index++) {
            EventCounter counter = counters.get(index);
            boolean location = target == Target.LOCATION && name.equals(counter.getLocation());
            boolean variable = target == Target.VARIABLE && counter.getVariable().getName().equals(name);

            if (location || variable) {
                usages.add(new TriggerUsage(TriggerUsage.Place.COUNTER, index, -1, null));
            }
        }

        for (MapPlayer player : customMap.getPlayers()) {
            MapText playerName = player.getName();
            MapForce force = player.getForce();

            if (target == Target.TEXT && playerName != null && name.equals(playerName.getKey()) ||
                target == Target.FORCE && force != null && name.equals(Integer.toString(force.getNumber()))) {
                usages.add(new TriggerUsage(TriggerUsage.Place.PLAYER, player.getSlotIndex(), -1, null));
            }
        }

        for (MapForce force : customMap.getForces()) {
            if (target == Target.TEXT && name.equals(force.getName().getKey())) {
                usages.add(new TriggerUsage(TriggerUsage.Place.FORCE, force.getNumber(), -1, null));
            }
        }

        MapText description = customMap.getInfo().getDescription();

        if (target == Target.TEXT && description != null && name.equals(description.getKey())) {
            usages.add(new TriggerUsage(TriggerUsage.Place.INFO, 0, -1, null));
        }

        for (MapText text : customMap.getBriefing().getTexts()) {
            if (target == Target.TEXT && name.equals(text.getKey())) {
                usages.add(new TriggerUsage(TriggerUsage.Place.BRIEFING, 0, -1, null));
            }
        }

        return usages;
    }

    private void addUsages(@NotNull List<@NotNull TriggerUsage> usages, @NotNull List<@NotNull TriggerPart> parts,
                           @NotNull List<@NotNull TriggerTypeDescriptor> descriptors, @NotNull Target target, @NotNull Object value, int index,
                           TriggerUsage.@NotNull Place place) {
        for (int partIndex = 0; partIndex < parts.size(); partIndex++) {
            TriggerPart part = parts.get(partIndex);
            TriggerTypeDescriptor descriptor = find(descriptors, part.getType());

            for (TriggerField field : descriptor != null ? descriptor.getFields() : List.<TriggerField>of()) {
                if (target.getKinds().contains(field.getKind()) && TriggerValues.isSame(value, part.findValue(field.getName()))) {
                    usages.add(new TriggerUsage(place, index, partIndex, field.getName()));
                }
            }
        }
    }

    /**
     * Renames a declaration and every reference to it: a location of the map, or a variable, a named unit or a text of the custom map. A
     * variable is also renamed where texts show it ({@code {name}}).
     *
     * @param map     the map
     * @param target  what the name names, not {@link Target#FORCE}
     * @param oldName the name or text key
     * @param newName the new name or text key
     */
    public void rename(@NotNull EditorMap map, @NotNull Target target, @NotNull String oldName, @NotNull String newName) {
        if (oldName.equals(newName)) {
            return;
        }

        CustomMapData customMap = map.getCustomMap();

        switch (target) {
            case LOCATION -> {
                List<RectangleRegion> locations = new ArrayList<>();

                for (RectangleRegion location : map.getLocations()) {
                    locations.add(location.getName().equals(oldName) ? new RectangleRegion(newName, location.getLeft(), location.getTop(),
                                                                                           location.getRight(), location.getBottom()) : location);
                }

                map.setLocations(locations);

                if (customMap != null) {
                    map.setCustomMap(renameCounterLocations(customMap, oldName, newName));
                }
            }
            case VARIABLE -> {
                TriggerVariable variable = customMap != null ? customMap.findVariable(oldName) : null;

                if (variable != null) {
                    TriggerVariable renamed = new TriggerVariable(newName, variable.getScope(), variable.getStartValue());

                    map.setCustomMap(renamePlaceholders(CustomMapEdits.setVariable(customMap, oldName, renamed), oldName, newName));
                    this.changeValues(map, Target.TEXT, value -> renamePlaceholders(value, oldName, newName));
                }
            }
            case NAMED_UNIT -> {
                NamedUnit unit = customMap != null ? customMap.findNamedUnit(oldName) : null;

                if (unit != null) {
                    NamedUnit renamed = new NamedUnit(newName, unit.getType(), unit.getSlotIndex(), unit.getX(), unit.getY(), unit.getHealth(),
                                                      unit.isInvincible());

                    map.setCustomMap(CustomMapEdits.setNamedUnit(customMap, oldName, renamed));
                }
            }
            case TEXT -> {
                MapText text = customMap != null ? customMap.findText(oldName) : null;

                if (text != null) {
                    map.setCustomMap(CustomMapEdits.setText(customMap, oldName, new MapText(newName, text.getTranslations())));
                }
            }
            case FORCE -> {
                return;
            }
        }

        Object oldValue = target.toValue(oldName);
        Object newValue = target.toValue(newName);

        this.changeValues(map, target, value -> oldValue.equals(value) ? newValue : value);
    }

    /**
     * Renames the references to a location: the fields of the triggers and the counters, not the location itself.
     *
     * @param map     the map
     * @param oldName the name of the location
     * @param newName the new name
     */
    public void renameLocationReferences(@NotNull EditorMap map, @NotNull String oldName, @NotNull String newName) {
        CustomMapData customMap = map.getCustomMap();

        if (customMap != null) {
            map.setCustomMap(renameCounterLocations(customMap, oldName, newName));
        }

        this.changeValues(map, Target.LOCATION, value -> oldName.equals(value) ? newName : value);
    }

    /**
     * Removes a force of the custom map of a map: its players belong to no force, the fields that name it get the current player,
     * and the forces after it move down by one number in every reference.
     *
     * @param map    the map, a custom map
     * @param number the number of the force
     */
    public void removeForce(@NotNull EditorMap map, int number) {
        CustomMapData customMap = map.getCustomMap();

        if (customMap == null || customMap.findForce(number) == null) {
            return;
        }

        map.setCustomMap(CustomMapEdits.removeForce(customMap, number));
        this.changeValues(map, Target.FORCE, value -> {
            Integer force = TriggerValues.findForceNumber(value);

            if (force == null || force < number) {
                return value;
            }

            return force == number ? TriggerValues.CURRENT_PLAYER : TriggerValues.createForceValue(force - 1);
        });
    }

    /**
     * Takes the players of a variable away from the conditions and actions that name a variable of the game, which has none.
     *
     * @param map the map
     */
    public void removeVariablePlayers(@NotNull EditorMap map) {
        this.changeTriggers(map, (descriptor, part) -> withoutVariablePlayers(map, descriptor, part));
    }

    /**
     * Takes the player of a variable away from a condition or an action that names a variable of the game, which has none.
     *
     * @param map     the map
     * @param actions {@code true} for an action, {@code false} for a condition
     * @param part    the condition or the action
     * @return the part without the player, or the part itself if it names no variable of the game or its type is unknown
     */
    public @NotNull TriggerPart removeVariablePlayers(@NotNull EditorMap map, boolean actions, @NotNull TriggerPart part) {
        TriggerTypeDescriptor descriptor = actions ? this.registry.findAction(part.getType()) : this.registry.findCondition(part.getType());

        return descriptor != null ? withoutVariablePlayers(map, descriptor, part) : part;
    }

    /**
     * Changes the values of every field that can name a target in the triggers of a map.
     */
    private void changeValues(@NotNull EditorMap map, @NotNull Target target, @NotNull UnaryOperator<@Nullable Object> change) {
        this.changeTriggers(map, (descriptor, part) -> {
            TriggerPart result = part;

            for (TriggerField field : descriptor.getFields()) {
                Object value = result.findValue(field.getName());

                if (target.getKinds().contains(field.getKind()) && value != null) {
                    result = result.withValue(field.getName(), change.apply(value));
                }
            }

            return result;
        });
    }

    /**
     * Changes every condition and action of a known type in the triggers of a map; a trigger without a change stays the same object.
     */
    private void changeTriggers(@NotNull EditorMap map,
                                @NotNull BiFunction<@NotNull TriggerTypeDescriptor, @NotNull TriggerPart, @NotNull TriggerPart> change) {
        List<Map<String, Object>> triggers = map.getTriggers();
        List<Map<String, Object>> changed = new ArrayList<>(triggers.size());
        boolean any = false;

        for (Map<String, Object> object : triggers) {
            EditorTrigger trigger = EditorTrigger.of(object);
            EditorTrigger result = trigger.withParts(false, changeParts(trigger.getConditions(), this.registry.getConditions(), change))
                                          .withParts(true, changeParts(trigger.getActions(), this.registry.getActions(), change));

            if (result.equals(trigger)) {
                changed.add(object);
            } else {
                changed.add(result.toJson());
                any = true;
            }
        }

        if (any) {
            map.setTriggers(changed);
        }
    }
}
