package org.fogofwarlabs.sc4j.smogfront.editor;

import org.jetbrains.annotations.NotNull;

/**
 * Names how the ground and smog tools paint.
 */
public enum PaintMode {
    /**
     * Paints the cells under the brush where the pointer goes.
     */
    BRUSH(EditorText.PAINT_BRUSH, "brush-square"),
    /**
     * Paints the brush along a straight line from the press to the release.
     */
    LINE(EditorText.PAINT_LINE, "line"),
    /**
     * Paints a rectangle of cells from the press to the release.
     */
    RECTANGLE(EditorText.PAINT_RECTANGLE, "rectangle"),
    /**
     * Paints the connected cells of the value of the pressed cell.
     */
    FILL(EditorText.PAINT_FILL, "fill"),
    /**
     * Takes the value of the pressed cell as the value to paint.
     */
    PICK(EditorText.PAINT_PICK, "pick");

    private final @NotNull EditorText text;
    private final @NotNull String icon;

    PaintMode(@NotNull EditorText text, @NotNull String icon) {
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
}
