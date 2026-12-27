package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.fogofwarlabs.sc4j.engine.trigger.PlayerSelector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Describes a field of a condition or action type in a map file ({@link TriggerTypeDescriptor}): its name, what it holds, whether it is
 * required, the value of a missing field and the names a choice field takes.
 */
public final class TriggerField {
    /**
     * Tells what a field holds and how it is written in a map file.
     */
    public enum Kind {
        /**
         * A player or a group of players ({@link PlayerSelector}): {@code "current"}, a slot index, {@code "all"}, {@code "allies"},
         * {@code "enemies"}, {@code "neutral"} or {@code {"type": "force", "force": N}}.
         */
        PLAYER,
        /**
         * The players whose values of the variable of the same condition or action are meant, as a {@link #PLAYER}. Only a variable held for each
         * player takes the field.
         */
        VARIABLE_PLAYER,
        /**
         * A unit type content id.
         */
        UNIT_TYPE,
        /**
         * A unit tag content id.
         */
        UNIT_TAG,
        /**
         * A resource kind content id.
         */
        RESOURCE_KIND,
        /**
         * A sound content id.
         */
        SOUND,
        /**
         * An order content id.
         */
        ORDER,
        /**
         * The name of a location of the map.
         */
        LOCATION,
        /**
         * The name of a variable of the map.
         */
        VARIABLE,
        /**
         * The name of a named unit of the map.
         */
        NAMED_UNIT,
        /**
         * A whole number.
         */
        NUMBER,
        /**
         * A text: {@code "@key"} for a declared text, a text in place, or an object of one text per language.
         */
        TEXT,
        /**
         * A comparison: {@code "at-least"}, {@code "at-most"} or {@code "exactly"}.
         */
        COMPARISON,
        /**
         * One of the names of the field's choices.
         */
        CHOICE,
        /**
         * A trigger timer index.
         */
        TIMER,
        /**
         * {@code true} or {@code false}.
         */
        BOOLEAN
    }

    /**
     * Creates a {@link TriggerField} instance of a required field.
     *
     * @param name the name of the field
     * @param kind what the field holds
     * @return the created {@link TriggerField} instance
     */
    public static @NotNull TriggerField required(@NotNull String name, @NotNull Kind kind) {
        return new TriggerField(name, kind, true, null, List.of());
    }

    /**
     * Creates a {@link TriggerField} instance of an optional field.
     *
     * @param name         the name of the field
     * @param kind         what the field holds
     * @param defaultValue the value of a missing field in its map file form, or {@code null} for none
     * @return the created {@link TriggerField} instance
     */
    public static @NotNull TriggerField optional(@NotNull String name, @NotNull Kind kind, @Nullable Object defaultValue) {
        return new TriggerField(name, kind, false, defaultValue, List.of());
    }

    /**
     * Creates a {@link TriggerField} instance of an optional choice field.
     *
     * @param name         the name of the field
     * @param defaultValue the choice of a missing field
     * @param choices      the names the field takes
     * @return the created {@link TriggerField} instance
     */
    public static @NotNull TriggerField choice(@NotNull String name, @NotNull String defaultValue, @NotNull String @NotNull ... choices) {
        return new TriggerField(name, Kind.CHOICE, false, defaultValue, List.of(choices));
    }


    private final @NotNull String name;
    private final @NotNull Kind kind;

    private final boolean required;
    private final @Nullable Object defaultValue;
    private final @NotNull List<@NotNull String> choices;

    /**
     * Creates a {@link TriggerField} instance.
     *
     * @param name         the name of the field
     * @param kind         what the field holds
     * @param required     whether the field must be present
     * @param defaultValue the value of a missing field in its map file form, or {@code null} for none
     * @param choices      the names a choice field takes, empty for another kind
     */
    public TriggerField(@NotNull String name, @NotNull Kind kind,
                        boolean required, @Nullable Object defaultValue, @NotNull List<@NotNull String> choices) {
        this.name = name;
        this.kind = kind;

        this.required     = required;
        this.defaultValue = defaultValue;
        this.choices      = List.copyOf(choices);
    }

    /**
     * @return the name of the field
     */
    public @NotNull String getName() {
        return this.name;
    }

    /**
     * @return what the field holds
     */
    public @NotNull Kind getKind() {
        return this.kind;
    }

    /**
     * @return {@code true} if the field must be present, {@code false} otherwise
     */
    public boolean isRequired() {
        return this.required;
    }

    /**
     * @return the value of a missing field in its map file form, or {@code null} for none
     */
    public @Nullable Object getDefaultValue() {
        return this.defaultValue;
    }

    /**
     * @return the names a choice field takes, empty for another kind
     */
    public @NotNull List<@NotNull String> getChoices() {
        return this.choices;
    }

    /**
     * @return the name of the field, for diagnostics
     */
    @Override
    public @NotNull String toString() {
        return this.name;
    }
}
