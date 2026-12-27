package org.fogofwarlabs.sc4j.smogfront.editor;

import org.jetbrains.annotations.NotNull;

/**
 * Names the shapes of the brush of the ground and smog tools.
 */
public enum BrushShape {
    /**
     * Paints a square of cells.
     */
    SQUARE(EditorText.BRUSH_SQUARE, "brush-square"),
    /**
     * Paints the cells whose centres lie in a circle.
     */
    ROUND(EditorText.BRUSH_ROUND, "brush-round");

    private final @NotNull EditorText text;
    private final @NotNull String icon;

    BrushShape(@NotNull EditorText text, @NotNull String icon) {
        this.text = text;
        this.icon = icon;
    }


    /**
     * @return the shown name
     */
    public @NotNull EditorText getText() {
        return this.text;
    }

    /**
     * @return the name of the icon
     */
    public @NotNull String getIcon() {
        return this.icon;
    }


    /**
     * Tells whether a cell of a brush is painted.
     *
     * @param size   the cells along each side of the brush
     * @param column the column inside the brush, from {@code 0}
     * @param row    the row inside the brush, from {@code 0}
     * @return {@code true} if the cell is painted, {@code false} otherwise
     */
    public boolean covers(int size, int column, int row) {
        if (this == SQUARE || size <= 2) {
            return true;
        }

        float middle = size * 0.5f;
        float distanceX = column + 0.5f - middle;
        float distanceY = row + 0.5f - middle;

        return distanceX * distanceX + distanceY * distanceY <= middle * middle;
    }
}
