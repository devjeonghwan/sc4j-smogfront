package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariable;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariableScope;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Changes the declarations of a custom map ({@link CustomMapData}): its info, players, forces, variables, counters, named units and texts. The
 * declarations do not change; each change returns new declarations. Declarations that point at others follow a change of them: the counters
 * of a replaced variable count into the new one, the players of a replaced force belong to the new one, and a player or a force whose name is a
 * declared text follows a renamed key.
 */
public final class CustomMapEdits {
    /**
     * The most forces a map declares in the editor.
     */
    public static final int MAXIMUM_FORCES = 4;

    /**
     * Holds the declarations while they change, and builds them with the references between them made again: each replaced or removed force
     * and variable is kept with what took its place.
     */
    private static final class Draft {
        /**
         * Follows the changes of a declaration to what stands in its place.
         *
         * @return the current declaration, or {@code null} if it was removed
         */
        private static <T> @Nullable T follow(@NotNull Map<@NotNull T, @Nullable T> changes, @Nullable T declaration) {
            T current = declaration;

            while (current != null && changes.containsKey(current)) {
                current = changes.get(current);
            }

            return current;
        }


        private @NotNull MapInfo info;

        private final @NotNull List<@NotNull MapPlayer> players;
        private final @NotNull List<@NotNull MapForce> forces;

        private final @NotNull List<@NotNull TriggerVariable> variables;
        private final @NotNull List<@NotNull TriggerVariable> carriedVariables;
        private final @NotNull List<@NotNull EventCounter> counters;

        private final @NotNull List<@NotNull NamedUnit> namedUnits;
        private final @NotNull List<@NotNull MapText> texts;

        private @NotNull MapBriefing briefing;

        private final @NotNull Map<@NotNull MapForce, @Nullable MapForce> forceChanges;
        private final @NotNull Map<@NotNull TriggerVariable, @Nullable TriggerVariable> variableChanges;

        private Draft(@NotNull MapInfo info) {
            this.info = info;

            this.players = new ArrayList<>();
            this.forces  = new ArrayList<>();

            this.variables        = new ArrayList<>();
            this.carriedVariables = new ArrayList<>();
            this.counters         = new ArrayList<>();

            this.namedUnits = new ArrayList<>();
            this.texts      = new ArrayList<>();

            this.briefing = MapBriefing.EMPTY;

            this.forceChanges    = new IdentityHashMap<>();
            this.variableChanges = new IdentityHashMap<>();
        }

        private Draft(@NotNull CustomMapData customMap) {
            this(customMap.getInfo());

            this.players.addAll(customMap.getPlayers());
            this.forces.addAll(customMap.getForces());

            this.variables.addAll(customMap.getVariables());
            this.carriedVariables.addAll(customMap.getCarriedVariables());
            this.counters.addAll(customMap.getCounters());

            this.namedUnits.addAll(customMap.getNamedUnits());
            this.texts.addAll(customMap.getTexts());

            this.briefing = customMap.getBriefing();
        }


        private void setForce(int index, @NotNull MapForce force) {
            this.forceChanges.put(this.forces.get(index), force);
            this.forces.set(index, force);
        }

        private void removeForce(int index) {
            this.forceChanges.put(this.forces.remove(index), null);

            for (int later = index; later < this.forces.size(); later++) {
                MapForce force = this.forces.get(later);

                this.setForce(later, new MapForce(later + 1, force.getName(), force.isAlliedVictory(), force.isSharedVision()));
            }
        }

        private void setVariable(int index, @NotNull TriggerVariable variable) {
            this.variableChanges.put(this.variables.get(index), variable);
            this.variables.set(index, variable);
        }

        private void removeVariable(int index) {
            this.variableChanges.put(this.variables.remove(index), null);
        }

        /**
         * Gives the players, the forces, the info and the briefing named by a text key the new text.
         */
        private void replaceText(@NotNull String oldKey, @NotNull MapText text) {
            for (int index = 0; index < this.forces.size(); index++) {
                MapForce force = this.forces.get(index);

                if (oldKey.equals(force.getName().getKey())) {
                    this.setForce(index, new MapForce(force.getNumber(), text, force.isAlliedVictory(), force.isSharedVision()));
                }
            }

            for (int index = 0; index < this.players.size(); index++) {
                MapPlayer player = this.players.get(index);
                MapText name = player.getName();

                if (name != null && oldKey.equals(name.getKey())) {
                    this.players.set(index, new MapPlayer(player.getSlotIndex(), player.getController(), player.getFaction(), player.getForce(), text,
                                                          player.getStartResources(), player.hasStartUnits()));
                }
            }

            MapText description = this.info.getDescription();

            if (description != null && oldKey.equals(description.getKey())) {
                this.info = new MapInfo(this.info.getMode(), text, this.info.getAuthor(), this.info.isEconomyShown());
            }

            this.briefing = this.briefing.withText(oldKey, text);
        }

        private @NotNull CustomMapData build() {
            CustomMapData.Builder builder = new CustomMapData.Builder().setInfo(this.info);

            this.forces.forEach(builder::addForce);

            for (MapPlayer player : this.players) {
                MapForce force = follow(this.forceChanges, player.getForce());

                if (force != player.getForce()) {
                    player = new MapPlayer(player.getSlotIndex(), player.getController(), player.getFaction(), force, player.getName(),
                                           player.getStartResources(), player.hasStartUnits());
                }

                builder.addPlayer(player);
            }

            this.variables.forEach(builder::addVariable);

            for (TriggerVariable carried : this.carriedVariables) {
                TriggerVariable variable = follow(this.variableChanges, carried);

                if (variable != null && variable.getScope() == TriggerVariableScope.GAME) {
                    builder.addCarriedVariable(variable);
                }
            }

            for (EventCounter counter : this.counters) {
                TriggerVariable variable = follow(this.variableChanges, counter.getVariable());

                if (variable != null) {
                    builder.addCounter(variable == counter.getVariable() ? counter
                                                                         : new EventCounter(variable, counter.getEvent(), counter.getUnitType(),
                                                                                            counter.getSlotIndex(), counter.getLocation()));
                }
            }

            this.namedUnits.forEach(builder::addNamedUnit);
            this.texts.forEach(builder::addText);

            return builder.setBriefing(this.briefing).build();
        }
    }

    /**
     * Creates the declarations of a new custom map: one player slot for each player, each played by a person who chooses a faction, without
     * forces, variables and texts.
     *
     * @param playerCount the players of the map
     * @return the declarations
     */
    public static @NotNull CustomMapData createCustomMap(int playerCount) {
        Draft draft = new Draft(new MapInfo(MapMode.CUSTOM, null, "", true));

        for (int slot = 0; slot < playerCount; slot++) {
            draft.players.add(createPlayer(slot));
        }

        return draft.build();
    }

    /**
     * Changes the player count: the slots from the count on are left out, and a new slot is played by a person who chooses a faction.
     *
     * @param customMap   the declarations
     * @param playerCount the players of the map
     * @return the changed declarations
     */
    public static @NotNull CustomMapData changePlayerCount(@NotNull CustomMapData customMap, int playerCount) {
        Draft draft = new Draft(customMap);

        draft.players.clear();

        for (int slot = 0; slot < playerCount; slot++) {
            MapPlayer player = customMap.findPlayer(slot);

            draft.players.add(player != null ? player : createPlayer(slot));
        }

        return draft.build();
    }

    /**
     * Returns the declarations with other info.
     *
     * @param customMap the declarations
     * @param info      the info
     * @return the changed declarations
     */
    public static @NotNull CustomMapData setInfo(@NotNull CustomMapData customMap, @NotNull MapInfo info) {
        Draft draft = new Draft(customMap);

        draft.info = info;

        return draft.build();
    }

    /**
     * Returns the declarations with a player slot replaced, or added if the slot has no player.
     *
     * @param customMap the declarations
     * @param player    the player, whose force is one of the declarations' forces or {@code null}
     * @return the changed declarations
     */
    public static @NotNull CustomMapData setPlayer(@NotNull CustomMapData customMap, @NotNull MapPlayer player) {
        Draft draft = new Draft(customMap);

        for (int index = 0; index < draft.players.size(); index++) {
            if (draft.players.get(index).getSlotIndex() == player.getSlotIndex()) {
                draft.players.set(index, player);

                return draft.build();
            }
        }

        draft.players.add(player);

        return draft.build();
    }

    /**
     * Returns the declarations with a force added after the others.
     *
     * @param customMap the declarations
     * @param name      the name of the force
     * @return the changed declarations
     */
    public static @NotNull CustomMapData addForce(@NotNull CustomMapData customMap, @NotNull MapText name) {
        Draft draft = new Draft(customMap);

        draft.forces.add(new MapForce(draft.forces.size() + 1, name, true, true));

        return draft.build();
    }

    /**
     * Returns the declarations with a force replaced; its players belong to the new force.
     *
     * @param customMap the declarations
     * @param force     the force, whose number is that of a declared force
     * @return the changed declarations
     */
    public static @NotNull CustomMapData setForce(@NotNull CustomMapData customMap, @NotNull MapForce force) {
        Draft draft = new Draft(customMap);

        draft.setForce(force.getNumber() - 1, force);

        return draft.build();
    }

    /**
     * Returns the declarations without a force: its players belong to no force, and the forces after it move down by one number.
     *
     * @param customMap the declarations
     * @param number    the number of the force
     * @return the changed declarations
     */
    public static @NotNull CustomMapData removeForce(@NotNull CustomMapData customMap, int number) {
        Draft draft = new Draft(customMap);

        draft.removeForce(number - 1);

        return draft.build();
    }

    /**
     * Returns the declarations with a variable replaced, or added after the others; the counters of the old variable count into the new one,
     * and a variable of the game stays carried.
     *
     * @param customMap the declarations
     * @param oldName   the name of the replaced variable, or {@code null} to add one
     * @param variable  the variable
     * @return the changed declarations
     */
    public static @NotNull CustomMapData setVariable(@NotNull CustomMapData customMap, @Nullable String oldName, @NotNull TriggerVariable variable) {
        Draft draft = new Draft(customMap);
        int index = oldName != null ? indexOfVariable(draft.variables, oldName) : -1;

        if (index < 0) {
            draft.variables.add(variable);
        } else {
            draft.setVariable(index, variable);
        }

        return draft.build();
    }

    /**
     * Returns the declarations without a variable and without its counters.
     *
     * @param customMap the declarations
     * @param name      the name of the variable
     * @return the changed declarations
     */
    public static @NotNull CustomMapData removeVariable(@NotNull CustomMapData customMap, @NotNull String name) {
        Draft draft = new Draft(customMap);
        int index = indexOfVariable(draft.variables, name);

        if (index >= 0) {
            draft.removeVariable(index);
        }

        return draft.build();
    }

    /**
     * Returns the declarations with a variable of the game carried on to the next mission of a campaign or not.
     *
     * @param customMap the declarations
     * @param name      the name of the variable
     * @param carried   whether the value goes on
     * @return the changed declarations
     */
    public static @NotNull CustomMapData setCarried(@NotNull CustomMapData customMap, @NotNull String name, boolean carried) {
        Draft draft = new Draft(customMap);

        draft.carriedVariables.removeIf(variable -> variable.getName().equals(name));

        if (carried) {
            draft.carriedVariables.add(draft.variables.get(indexOfVariable(draft.variables, name)));
        }

        return draft.build();
    }

    private static int indexOfVariable(@NotNull List<@NotNull TriggerVariable> variables, @NotNull String name) {
        for (int index = 0; index < variables.size(); index++) {
            if (variables.get(index).getName().equals(name)) {
                return index;
            }
        }

        return -1;
    }

    /**
     * Returns the declarations with a counter replaced, or added after the others.
     *
     * @param customMap the declarations
     * @param index     the position of the replaced counter, or {@code -1} to add one
     * @param counter   the counter, whose variable is a declared variable
     * @return the changed declarations
     */
    public static @NotNull CustomMapData setCounter(@NotNull CustomMapData customMap, int index, @NotNull EventCounter counter) {
        Draft draft = new Draft(customMap);

        if (index < 0) {
            draft.counters.add(counter);
        } else {
            draft.counters.set(index, counter);
        }

        return draft.build();
    }

    /**
     * Returns the declarations without a counter.
     *
     * @param customMap the declarations
     * @param index     the position of the counter
     * @return the changed declarations
     */
    public static @NotNull CustomMapData removeCounter(@NotNull CustomMapData customMap, int index) {
        Draft draft = new Draft(customMap);

        draft.counters.remove(index);

        return draft.build();
    }

    /**
     * Returns the declarations with a named unit replaced, or added after the others.
     *
     * @param customMap the declarations
     * @param oldName   the name of the replaced unit, or {@code null} to add one
     * @param unit      the unit
     * @return the changed declarations
     */
    public static @NotNull CustomMapData setNamedUnit(@NotNull CustomMapData customMap, @Nullable String oldName, @NotNull NamedUnit unit) {
        Draft draft = new Draft(customMap);

        for (int index = 0; index < draft.namedUnits.size(); index++) {
            if (draft.namedUnits.get(index).getName().equals(oldName)) {
                draft.namedUnits.set(index, unit);

                return draft.build();
            }
        }

        draft.namedUnits.add(unit);

        return draft.build();
    }

    /**
     * Returns the declarations without a named unit.
     *
     * @param customMap the declarations
     * @param name      the name of the unit
     * @return the changed declarations
     */
    public static @NotNull CustomMapData removeNamedUnit(@NotNull CustomMapData customMap, @NotNull String name) {
        Draft draft = new Draft(customMap);

        draft.namedUnits.removeIf(unit -> unit.getName().equals(name));

        return draft.build();
    }

    /**
     * Returns the declarations with a text replaced, or added after the others; a player or a force named by the old key gets the new text.
     *
     * @param customMap the declarations
     * @param oldKey    the key of the replaced text, or {@code null} to add one
     * @param text      the text, with its key
     * @return the changed declarations
     */
    public static @NotNull CustomMapData setText(@NotNull CustomMapData customMap, @Nullable String oldKey, @NotNull MapText text) {
        Draft draft = new Draft(customMap);
        boolean replaced = false;

        for (int index = 0; index < draft.texts.size(); index++) {
            if (Objects.equals(draft.texts.get(index).getKey(), oldKey)) {
                draft.texts.set(index, text);
                replaced = true;
            }
        }

        if (!replaced) {
            draft.texts.add(text);
        }

        if (oldKey != null) {
            draft.replaceText(oldKey, text);
        }

        return draft.build();
    }

    /**
     * Returns the declarations without a text.
     *
     * @param customMap the declarations
     * @param key       the key of the text
     * @return the changed declarations
     */
    public static @NotNull CustomMapData removeText(@NotNull CustomMapData customMap, @NotNull String key) {
        Draft draft = new Draft(customMap);

        draft.texts.removeIf(text -> key.equals(text.getKey()));

        return draft.build();
    }

    /**
     * Creates the text of one language under a key, with the English text the same when the language is another.
     *
     * @param key      the key, or {@code null} for a text in place
     * @param language the tag of the language, such as {@code ko}
     * @param text     the text
     * @param original the text it replaces, whose other languages are kept, or {@code null} for none
     * @return the text
     */
    public static @NotNull MapText createText(@Nullable String key, @NotNull String language, @NotNull String text, @Nullable MapText original) {
        Map<String, String> translations = new LinkedHashMap<>(original != null ? original.getTranslations() : Map.of());

        translations.put(language, text);
        translations.putIfAbsent(MapText.DEFAULT_LANGUAGE, text);

        return new MapText(key, translations);
    }

    private static @NotNull MapPlayer createPlayer(int slot) {
        return new MapPlayer(slot, MapPlayerController.HUMAN, null, null, null, MapPlayer.RULES_START_RESOURCES, true);
    }
}
