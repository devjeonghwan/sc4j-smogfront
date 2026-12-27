package org.fogofwarlabs.sc4j.smogfront.editor.tool;

import org.fogofwarlabs.sc4j.engine.client.input.Key;
import org.fogofwarlabs.sc4j.smogfront.editor.*;
import org.fogofwarlabs.sc4j.smogfront.editor.item.MapItem;
import org.fogofwarlabs.sc4j.smogfront.editor.ui.MenuItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Does what a left click or drag on the map does while a tool is chosen, and gives the tool's marks and its context menu. The workspace hands
 * the tool the pointer over the map; moving and zooming the view are the workspace's own and the same in every tool.
 * <p>
 * The context menu of every tool works on the selection: a right click on an item that is not selected selects it first, and the menu has cut,
 * copy, paste at the pointer, duplicate, delete and select all.
 */
public abstract class MapTool {
    /**
     * The distance in screen pixels within which a click still picks an item.
     */
    protected static final float PICK_REACH = 4;

    private final @NotNull EditorSession session;

    /**
     * Creates a {@link MapTool} instance.
     *
     * @param session the session the tool works on
     */
    protected MapTool(@NotNull EditorSession session) {
        this.session = session;
    }


    /**
     * @return the session the tool works on
     */
    public final @NotNull EditorSession getSession() {
        return this.session;
    }

    /**
     * @return the tool this class does
     */
    public abstract @NotNull EditorTool getKind();

    /**
     * @return {@code true} while a press of the tool goes on, {@code false} otherwise
     */
    public boolean isBusy() {
        return false;
    }

    /**
     * @return the width of a walk cell of the map in world units
     */
    protected final float getWalkStep() {
        return (float) this.session.getMap().getTileGrid().getCellWidth() / this.session.getMap().getWalkDivisions();
    }


    /**
     * Takes a left press on the map.
     *
     * @param pointer the pointer
     */
    public void press(@NotNull MapPointer pointer) {
    }

    /**
     * Takes a move of the pointer while the left button that pressed on the map is held.
     *
     * @param pointer the pointer
     */
    public void drag(@NotNull MapPointer pointer) {
    }

    /**
     * Takes the release of the left button that pressed on the map.
     *
     * @param pointer the pointer
     */
    public void release(@NotNull MapPointer pointer) {
    }

    /**
     * Takes a move of the pointer over the map while no button is held, or its leaving of the map.
     *
     * @param pointer the pointer, or {@code null} once it left the map
     */
    public void hover(@Nullable MapPointer pointer) {
    }

    /**
     * Stops what a press began without finishing it, such as when the tool changes or Escape is pressed during a drag; what it changed so far
     * stays as one step of the history.
     */
    public void cancel() {
    }

    /**
     * Takes a key the workspace did not use.
     *
     * @param key     the key
     * @param shift   whether a shift key is held
     * @param control whether a control key is held
     * @return {@code true} if the tool used the key, {@code false} otherwise
     */
    public boolean handleKey(@NotNull Key key, boolean shift, boolean control) {
        return false;
    }

    /**
     * Sets the tool's marks of the map view.
     *
     * @param marks the marks, cleared before
     */
    public void mark(EditorView.@NotNull Marks marks) {
    }

    /**
     * Draws the tool's marks over the map that the view does not draw.
     *
     * @param overlay draws in world units
     */
    public void draw(@NotNull MapOverlay overlay) {
    }

    /**
     * Gives the context menu of a right click on the map.
     *
     * @param pointer the pointer
     * @return the entries
     */
    public @NotNull List<@NotNull MenuItem> findContextMenu(@NotNull MapPointer pointer) {
        EditorSession current = this.session;
        EditorTexts texts = current.getTexts();
        MapItem item = current.findItemAt(pointer.getWorldX(), pointer.getWorldY(), pointer.toWorld(PICK_REACH), pointer.getZoom());
        List<MenuItem> items = new ArrayList<>();

        if (item != null && !current.getSelection().contains(item)) {
            current.select(List.of(item));
        }

        boolean selected = !current.getSelection().isEmpty();

        items.add(MenuItem.of(texts.get(EditorText.CUT), null, current::cutSelection, () -> selected));
        items.add(MenuItem.of(texts.get(EditorText.COPY), null, current::copySelection, () -> selected));
        items.add(MenuItem.of(texts.get(EditorText.PASTE), null, () -> current.paste(pointer.getWorldX(), pointer.getWorldY()), current::canPaste));
        items.add(MenuItem.of(texts.get(EditorText.DUPLICATE), "duplicate", current::duplicateSelection, () -> selected));
        items.add(MenuItem.of(texts.get(EditorText.DELETE), "remove", current::deleteSelection, () -> selected));
        items.add(MenuItem.separator());
        items.add(MenuItem.of(texts.get(EditorText.SELECT_ALL), null, current::selectAll, () -> true));

        return items;
    }

    /**
     * Rounds a world distance to the walk cells of the map, the steps units and locations stand on.
     *
     * @param distance the distance in world units
     * @return the rounded distance
     */
    protected final int snapToWalkStep(float distance) {
        float step = this.getWalkStep();

        return Math.round(Math.round(distance / step) * step);
    }
}
