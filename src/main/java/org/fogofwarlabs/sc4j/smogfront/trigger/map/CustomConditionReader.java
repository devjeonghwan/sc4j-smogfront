package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.fogofwarlabs.sc4j.engine.trigger.TriggerCondition;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * Reads the condition object of one condition type of a custom map file into a condition.
 */
@FunctionalInterface
public interface CustomConditionReader {
    /**
     * Reads a condition.
     *
     * @param fields the fields of the condition object, with the declarations of the map
     * @return the condition
     * @throws IOException if a field is missing or invalid
     */
    @NotNull TriggerCondition read(@NotNull CustomTriggerFields fields) throws IOException;
}
