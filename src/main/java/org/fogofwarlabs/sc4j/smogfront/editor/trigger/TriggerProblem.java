package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Holds a problem of a condition, an action or a trigger ({@link TriggerChecks}): the field it is in, if any, and the message shown at the
 * line.
 */
public final class TriggerProblem {
    private final @Nullable String field;
    private final @NotNull String message;

    /**
     * Creates a {@link TriggerProblem} instance.
     *
     * @param field   the name of the field the problem is in, or {@code null} for the whole part or trigger
     * @param message the message in the language of the window
     */
    public TriggerProblem(@Nullable String field, @NotNull String message) {
        this.field   = field;
        this.message = message;
    }


    /**
     * @return the message in the language of the window
     */
    public @NotNull String getMessage() {
        return this.message;
    }


    /**
     * @return the name of the field the problem is in, or {@code null} for the whole part or trigger
     */
    public @Nullable String findField() {
        return this.field;
    }

    /**
     * @return the field and the message, for diagnostics
     */
    @Override
    public @NotNull String toString() {
        return this.field != null ? this.field + ": " + this.message : this.message;
    }
}
