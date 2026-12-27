package org.fogofwarlabs.sc4j.smogfront.mode;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.base.json.JsonObjectReader;
import org.fogofwarlabs.sc4j.engine.content.property.PropertyReadContext;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * What an order that switches the mode of a unit does ({@link ModeProperties#KIND}).
 */
public enum ModeKind {
    /**
     * No mode order.
     */
    NONE("none"),
    /**
     * A unit changes its stance: a vehicle deploys or packs, a building locks down or opens, a soldier braces or stands up.
     */
    STANCE("stance"),
    /**
     * A unit swaps its module at a swap station ({@link ModuleSwaps}).
     */
    MODULE("module"),
    /**
     * A camp is raised to its next level.
     */
    RAISE("raise");

    /**
     * Reads a mode kind from a data file: its lower-case name.
     *
     * @param value    the parsed JSON value
     * @param location the location of the value, for diagnostics
     * @param context  resolves content ids; not used
     * @return the mode kind
     * @throws IOException if the value names no mode kind
     */
    public static @NotNull ModeKind readJson(@NotNull Object value, @NotNull String location, @NotNull PropertyReadContext context) throws IOException {
        String text = JsonObjectReader.toText(value, location);

        for (ModeKind kind : values()) {
            if (kind.name.equals(text)) {
                return kind;
            }
        }

        throw Exceptions.newIOException("{0}: unknown mode kind {1}.", location, text);
    }


    private final @NotNull String name;

    ModeKind(@NotNull String name) {
        this.name = name;
    }

    /**
     * @return the name of the mode kind in data files
     */
    public @NotNull String getName() {
        return this.name;
    }
}
