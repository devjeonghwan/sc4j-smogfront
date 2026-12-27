package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.fogofwarlabs.sc4j.base.json.JsonObjectReader;
import org.fogofwarlabs.sc4j.base.json.JsonWriterUtils;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.game.GameOption;
import org.fogofwarlabs.sc4j.engine.game.GameOptions;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariable;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariables;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.CustomMapData;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Holds the values one game hands to a later one by the names of the variables that hold them
 * ({@link CustomMapData#getCarriedVariables}): taken from a game with {@link #take}, given to a game as one option of its setup
 * ({@link #OPTION}), and given to its variables when the game starts. As a part of the setup the values are in the replay of the game.
 */
public final class CarriedValues {
    /**
     * Values that hold nothing.
     */
    public static final @NotNull CarriedValues EMPTY = new CarriedValues(Map.of());

    private static final @NotNull String NO_VALUES = "";

    /**
     * The game option of the carried values: a JSON object of one number per name, or an empty text for none.
     */
    public static final @NotNull GameOption<String> OPTION = GameOption.of("smogfront.carried-values", String.class, NO_VALUES);

    /**
     * Reads the carried values of the options of a game.
     *
     * @param options the options of the game's setup
     * @return the values, {@link #EMPTY} for a setup without values and for a text that is no JSON object of numbers
     */
    public static @NotNull CarriedValues of(@NotNull GameOptions options) {
        String text = options.get(OPTION);

        if (text.isEmpty()) {
            return EMPTY;
        }

        try {
            return read(JsonObjectReader.parse(text.getBytes(StandardCharsets.UTF_8), OPTION.getName()));
        } catch (IOException exception) {
            return EMPTY;
        }
    }

    /**
     * Reads carried values from a JSON object of one number per name.
     *
     * @param object the object
     * @return the values
     * @throws IOException if a value is no whole number
     */
    public static @NotNull CarriedValues read(@NotNull JsonObjectReader object) throws IOException {
        Map<String, Integer> values = new LinkedHashMap<>();

        for (Object key : object.getNames()) {
            String name = String.valueOf(key);

            values.put(name, object.getInt(name));
        }

        return new CarriedValues(values);
    }

    /**
     * Takes the current values of the carried variables of a game's map.
     *
     * @param game the game
     * @return the values, {@link #EMPTY} for a game whose map is not a custom map or carries no variable
     */
    public static @NotNull CarriedValues take(@NotNull Game game) {
        CustomMapData data = CustomMapUtils.findData(game);

        if (data == null) {
            return EMPTY;
        }

        Map<String, Integer> values = new LinkedHashMap<>();

        for (TriggerVariable variable : data.getCarriedVariables()) {
            values.put(variable.getName(), game.getSystem(TriggerVariables.KEY).get(variable));
        }

        return values.isEmpty() ? EMPTY : new CarriedValues(values);
    }


    private final @NotNull Map<@NotNull String, @NotNull Integer> values;

    /**
     * Creates a {@link CarriedValues} instance.
     *
     * @param values the value of each name
     */
    public CarriedValues(@NotNull Map<@NotNull String, @NotNull Integer> values) {
        this.values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    /**
     * @return the value of each name in the order they were added
     */
    public @NotNull Map<@NotNull String, @NotNull Integer> getValues() {
        return this.values;
    }

    /**
     * @return {@code true} if there is no value, {@code false} otherwise
     */
    public boolean isEmpty() {
        return this.values.isEmpty();
    }


    /**
     * Tests whether there is a value of a name.
     *
     * @param name the name
     * @return {@code true} if there is a value, {@code false} otherwise
     */
    public boolean has(@NotNull String name) {
        return this.values.containsKey(name);
    }

    /**
     * Returns the value of a name.
     *
     * @param name the name
     * @return the value, {@code 0} for a name without value
     */
    public int get(@NotNull String name) {
        return this.values.getOrDefault(name, 0);
    }

    /**
     * Returns these values with others over them.
     *
     * @param others the values that replace those of the same names
     * @return the values of both
     */
    public @NotNull CarriedValues with(@NotNull CarriedValues others) {
        Map<String, Integer> merged = new LinkedHashMap<>(this.values);

        merged.putAll(others.values);

        return new CarriedValues(merged);
    }

    /**
     * Adds the values to the options of a game's setup; no values leave the option unset.
     *
     * @param options the options
     */
    public void addTo(GameOptions.@NotNull Builder options) {
        if (!this.values.isEmpty()) {
            options.set(OPTION, this.toString());
        }
    }

    /**
     * @return the values as a JSON object, the form of the game option
     */
    @Override
    public @NotNull String toString() {
        return JsonWriterUtils.write(this.values);
    }
}
