package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * Reads the action object of one action type of a custom map file into an action.
 */
@FunctionalInterface
public interface CustomActionReader {
    /**
     * Reads an action.
     *
     * @param fields the fields of the action object, with the declarations of the map
     * @return the action
     * @throws IOException if a field is missing or invalid
     */
    @NotNull TriggerAction read(@NotNull CustomTriggerFields fields) throws IOException;
}
