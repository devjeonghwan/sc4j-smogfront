package org.fogofwarlabs.sc4j.smogfront.editor;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps the changes of an edited map in order, so that they can be taken back one by one and made again ({@link MapEdit}), and whether the
 * map changed since it was last saved.
 * <p>
 * A new change drops the changes that were taken back. The history keeps the last {@value #LIMIT} changes; an older one cannot be taken back.
 */
public final class EditHistory {
    /**
     * The most changes the history keeps.
     */
    public static final int LIMIT = 200;

    private static final int NOT_SAVED = -1;

    private final @NotNull List<@NotNull MapEdit> edits;
    private int position;
    private int savedPosition;

    /**
     * Creates an {@link EditHistory} instance without changes, of a map in its saved state.
     */
    public EditHistory() {
        this.edits         = new ArrayList<>();
        this.position      = 0;
        this.savedPosition = 0;
    }

    /**
     * @return {@code true} if a change can be taken back, {@code false} otherwise
     */
    public boolean canUndo() {
        return this.position > 0;
    }

    /**
     * @return {@code true} if a change that was taken back can be made again, {@code false} otherwise
     */
    public boolean canRedo() {
        return this.position < this.edits.size();
    }

    /**
     * @return {@code true} if the map changed since it was last saved, {@code false} otherwise
     */
    public boolean isChanged() {
        return this.position != this.savedPosition;
    }


    /**
     * Adds a change that was made to the map, dropping the changes that were taken back.
     *
     * @param edit the change, already made
     */
    public void add(@NotNull MapEdit edit) {
        if (this.savedPosition > this.position) {
            this.savedPosition = NOT_SAVED;
        }

        this.edits.subList(this.position, this.edits.size()).clear();
        this.edits.add(edit);
        this.position++;

        if (this.edits.size() > LIMIT) {
            this.edits.removeFirst();
            this.position--;
            this.savedPosition = this.savedPosition > 0 ? this.savedPosition - 1 : NOT_SAVED;
        }
    }

    /**
     * Takes the last change back.
     *
     * @param map the edited map
     * @return {@code true} if a change was taken back, {@code false} otherwise
     */
    public boolean undo(@NotNull EditorMap map) {
        if (!this.canUndo()) {
            return false;
        }

        this.position--;
        this.edits.get(this.position).undo(map);

        return true;
    }

    /**
     * Makes the last change that was taken back again.
     *
     * @param map the edited map
     * @return {@code true} if a change was made again, {@code false} otherwise
     */
    public boolean redo(@NotNull EditorMap map) {
        if (!this.canRedo()) {
            return false;
        }

        this.edits.get(this.position).redo(map);
        this.position++;

        return true;
    }

    /**
     * Marks the map's present state as not saved, such as of a map restored from a recovery copy.
     */
    public void markUnsaved() {
        this.savedPosition = NOT_SAVED;
    }

    /**
     * Marks the map's present state as saved.
     */
    public void markSaved() {
        this.savedPosition = this.position;
    }
}
