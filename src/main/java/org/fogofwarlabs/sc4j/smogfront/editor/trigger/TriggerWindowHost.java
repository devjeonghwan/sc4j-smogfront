package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.fogofwarlabs.sc4j.smogfront.editor.EditorMap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Connects the trigger window ({@link TriggerWindow}) to the editor that opens it: the edited map, the recording of its changes in the editor's
 * history, undo and redo, and picking a location or a named unit on the map.
 */
public interface TriggerWindowHost {
    /**
     * @return the edited map
     */
    @NotNull EditorMap getMap();

    /**
     * Records a change of the map: runs it and keeps it as one step of the editor's history.
     *
     * @param change the change
     */
    void change(@NotNull Runnable change);

    /**
     * Takes the last change back.
     *
     * @return {@code true} if a change was taken back, {@code false} if there was none
     */
    boolean undo();

    /**
     * Makes the last change that was taken back again.
     *
     * @return {@code true} if a change was made again, {@code false} if there was none
     */
    boolean redo();

    /**
     * @return {@code true} if a change can be taken back, {@code false} otherwise
     */
    boolean canUndo();

    /**
     * @return {@code true} if a change that was taken back can be made again, {@code false} otherwise
     */
    boolean canRedo();

    /**
     * Tells whether a name can be picked on the map: a location or a named unit. The default is {@code false}.
     *
     * @param target what the name names
     * @return {@code true} if {@link #pick} can pick it, {@code false} otherwise
     */
    default boolean canPick(TriggerReferences.@NotNull Target target) {
        return false;
    }

    /**
     * Lets the person pick a location or a named unit on the map while the trigger window steps aside. The host calls {@code done} once when
     * the pick ends, and the window then shows again.
     *
     * @param target what to pick, one {@link #canPick} takes
     * @param done   takes the name of what was picked, or {@code null} if the pick was cancelled
     */
    default void pick(TriggerReferences.@NotNull Target target, @NotNull Consumer<@Nullable String> done) {
        done.accept(null);
    }
}
