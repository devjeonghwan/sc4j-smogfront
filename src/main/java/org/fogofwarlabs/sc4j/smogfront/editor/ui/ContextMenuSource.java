package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Gives the context menu of a widget at a point; an {@link EditorLayer} opens it on a right click on the widget.
 */
public interface ContextMenuSource {
    /**
     * Finds the entries of the context menu at a point of the widget, after the widget reacted to the right click (such as choosing the row
     * under it).
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     * @return the entries, or {@code null} for no menu
     */
    @Nullable List<@NotNull MenuItem> findContextMenu(float x, float y);
}
