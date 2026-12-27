package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.jetbrains.annotations.Nullable;

/**
 * Gives the tooltip of a widget at a point; an {@link EditorLayer} shows it when the pointer rests on the widget.
 */
public interface TooltipSource {
    /**
     * Finds the tooltip at a point of the widget.
     *
     * @param x the x relative to the widget
     * @param y the y relative to the widget
     * @return the tooltip, or {@code null} for none
     */
    @Nullable String findTooltip(float x, float y);
}
