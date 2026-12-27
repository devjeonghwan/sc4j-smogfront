package org.fogofwarlabs.sc4j.smogfront.editor;

import org.jetbrains.annotations.NotNull;

/**
 * Represents one change of an edited map that can be taken back and made again ({@link EditHistory}): a stroke of a brush, a placed or removed
 * object.
 */
public interface MapEdit {
    /**
     * Takes the change back: the map returns to its state before the change.
     *
     * @param map the edited map, in its state after the change
     */
    void undo(@NotNull EditorMap map);

    /**
     * Makes the change again: the map returns to its state after the change.
     *
     * @param map the edited map, in its state before the change
     */
    void redo(@NotNull EditorMap map);
}
