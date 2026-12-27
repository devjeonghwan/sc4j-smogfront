package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.TriggerField;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.TriggerTypeDescriptor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Holds one condition or action of a trigger while it is edited: the name of its type and its field values in their map file form, as the JSON
 * object of the map file holds them. A part does not change; each change makes a new part.
 */
public final class TriggerPart {
    /**
     * The field of a part object that names its type.
     */
    public static final @NotNull String TYPE_FIELD = "type";

    /**
     * Creates a {@link TriggerPart} instance from the JSON object of the map file.
     *
     * @param object the object, with its {@value #TYPE_FIELD}
     * @return the created {@link TriggerPart} instance
     * @throws IllegalArgumentException if the object has no type name
     */
    public static @NotNull TriggerPart of(@NotNull Map<@NotNull String, @Nullable Object> object) {
        if (!(object.get(TYPE_FIELD) instanceof String type)) {
            throw Exceptions.newIllegalArgumentException("The trigger part {0} has no type.", object);
        }

        Map<String, Object> values = new LinkedHashMap<>(object);

        values.remove(TYPE_FIELD);

        return new TriggerPart(type, values);
    }

    /**
     * Creates a {@link TriggerPart} instance of a type with no field values, so that every field has its default.
     *
     * @param descriptor the type
     * @return the created {@link TriggerPart} instance
     */
    public static @NotNull TriggerPart create(@NotNull TriggerTypeDescriptor descriptor) {
        return new TriggerPart(descriptor.getName(), Map.of());
    }

    /**
     * Finds a field of a type.
     *
     * @param descriptor the type
     * @param name       the name of the field
     * @return the field, or {@code null} if the type has none of the name
     */
    public static @Nullable TriggerField findField(@NotNull TriggerTypeDescriptor descriptor, @NotNull String name) {
        for (TriggerField field : descriptor.getFields()) {
            if (field.getName().equals(name)) {
                return field;
            }
        }

        return null;
    }


    private final @NotNull String type;
    private final @NotNull Map<@NotNull String, @NotNull Object> values;

    private TriggerPart(@NotNull String type, @NotNull Map<@NotNull String, @Nullable Object> values) {
        Map<String, Object> kept = new LinkedHashMap<>();

        for (Map.Entry<String, Object> entry : values.entrySet()) {
            if (entry.getValue() != null) {
                kept.put(entry.getKey(), entry.getValue());
            }
        }

        this.type   = type;
        this.values = Collections.unmodifiableMap(kept);
    }


    /**
     * @return the name of the type in map files, such as {@code unit-count}
     */
    public @NotNull String getType() {
        return this.type;
    }

    /**
     * @return the field values that are set, in map file form, unmodifiable
     */
    public @NotNull Map<@NotNull String, @NotNull Object> getValues() {
        return this.values;
    }


    /**
     * Returns the value of a field that is set.
     *
     * @param name the name of the field
     * @return the value in map file form, or {@code null} if it is not set
     */
    public @Nullable Object findValue(@NotNull String name) {
        return this.values.get(name);
    }

    /**
     * Returns the value of a field as the game reads it: its set value, else its default.
     *
     * @param field the field
     * @return the value in map file form, or {@code null} if it is neither set nor has a default
     */
    public @Nullable Object getValue(@NotNull TriggerField field) {
        Object value = this.values.get(field.getName());

        return value != null ? value : field.getDefaultValue();
    }

    /**
     * Returns the part with one field value changed.
     *
     * @param name  the name of the field
     * @param value the value in map file form, or {@code null} to take it away
     * @return the changed part, or this part if the value is the same
     */
    public @NotNull TriggerPart withValue(@NotNull String name, @Nullable Object value) {
        if (Objects.equals(this.values.get(name), value)) {
            return this;
        }

        Map<String, Object> changed = new LinkedHashMap<>(this.values);

        changed.put(name, value);

        return new TriggerPart(this.type, changed);
    }

    /**
     * @return the JSON object of the map file: its type first, then the set fields
     */
    public @NotNull Map<@NotNull String, @Nullable Object> toJson() {
        Map<String, Object> object = new LinkedHashMap<>();

        object.put(TYPE_FIELD, this.type);
        object.putAll(this.values);

        return object;
    }

    /**
     * Checks whether an object is a part of the same type with the same field values.
     *
     * @param other the object
     * @return {@code true} if it is an equal part, {@code false} otherwise
     */
    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof TriggerPart part && this.type.equals(part.type) && this.values.equals(part.values);
    }

    /**
     * @return a hash of the type and the field values
     */
    @Override
    public int hashCode() {
        return Objects.hash(this.type, this.values);
    }

    /**
     * @return the JSON object, for diagnostics
     */
    @Override
    public @NotNull String toString() {
        return this.toJson().toString();
    }
}
