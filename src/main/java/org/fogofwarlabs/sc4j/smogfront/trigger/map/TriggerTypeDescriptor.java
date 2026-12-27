package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Describes a condition or action type of a map file: its name in the {@code type} field and its fields, so an editor builds the form of a
 * condition or action from the same registry that reads and writes it ({@link TriggerTypeRegistry}).
 */
public final class TriggerTypeDescriptor {
    /**
     * Tells whether a type is a condition or an action.
     */
    public enum Category {
        /**
         * A condition type.
         */
        CONDITION,
        /**
         * An action type.
         */
        ACTION
    }


    private final @NotNull String name;
    private final @NotNull Category category;
    private final @NotNull List<@NotNull TriggerField> fields;

    /**
     * Creates a {@link TriggerTypeDescriptor} instance.
     *
     * @param name     the name of the type in the {@code type} field
     * @param category whether the type is a condition or an action
     * @param fields   the fields of the type in form order
     */
    public TriggerTypeDescriptor(@NotNull String name, @NotNull Category category, @NotNull List<@NotNull TriggerField> fields) {
        this.name     = name;
        this.category = category;
        this.fields   = List.copyOf(fields);
    }

    /**
     * @return the name of the type in the {@code type} field
     */
    public @NotNull String getName() {
        return this.name;
    }

    /**
     * @return the fields of the type in form order
     */
    public @NotNull List<@NotNull TriggerField> getFields() {
        return this.fields;
    }

    /**
     * @return the name of the type, for diagnostics
     */
    @Override
    public @NotNull String toString() {
        return this.name;
    }
}
