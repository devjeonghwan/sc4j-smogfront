package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.jetbrains.annotations.NotNull;

/**
 * Holds one value a field of a condition or action can take, in its map file form, with its shown name ({@link TriggerValues#getChoices}).
 */
public final class TriggerChoice {
    private final @NotNull Object value;
    private final @NotNull String name;

    /**
     * Creates a {@link TriggerChoice} instance.
     *
     * @param value the value in map file form
     * @param name  the shown name
     */
    public TriggerChoice(@NotNull Object value, @NotNull String name) {
        this.value = value;
        this.name  = name;
    }


    /**
     * @return the value in map file form
     */
    public @NotNull Object getValue() {
        return this.value;
    }

    /**
     * @return the shown name
     */
    public @NotNull String getName() {
        return this.name;
    }


    /**
     * @return the shown name, for diagnostics
     */
    @Override
    public @NotNull String toString() {
        return this.name;
    }
}
