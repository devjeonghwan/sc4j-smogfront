package org.fogofwarlabs.sc4j.smogfront.editor.tool;

import org.fogofwarlabs.sc4j.smogfront.editor.CellEdit;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorSession;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorTool;
import org.jetbrains.annotations.NotNull;

/**
 * Paints the chosen ground and lays the tiles of the painted cells and their neighbours; a pick takes the ground of a cell.
 */
public final class GroundTool extends BrushTool {
    /**
     * Creates a {@link GroundTool} instance.
     *
     * @param session the session the tool works on
     */
    public GroundTool(@NotNull EditorSession session) {
        super(session);
    }


    /**
     * @return the tool this class does
     */
    @Override
    public @NotNull EditorTool getKind() {
        return EditorTool.GROUND;
    }


    /**
     * Paints the value of the tool into a cell of a stroke.
     *
     * @param stroke the stroke
     * @param column the column
     * @param row    the row
     */
    @Override
    protected void paintCell(CellEdit.@NotNull Builder stroke, int column, int row) {
        stroke.setGround(column, row, this.getSession().getOptions().getGround());
    }

    /**
     * Finishes the painted cells of a rectangle, such as by laying their tiles. The default does nothing.
     *
     * @param stroke the stroke
     * @param left   the first column
     * @param top    the first row
     * @param right  the last column
     * @param bottom the last row
     */
    @Override
    protected void finishCells(CellEdit.@NotNull Builder stroke, int left, int top, int right, int bottom) {
        this.getSession().getTiling().layTiles(stroke, left, top, right, bottom);
    }

    /**
     * Gives the value of a cell that a fill compares and a pick takes.
     *
     * @param column the column
     * @param row    the row
     * @return the value
     */
    @Override
    protected int readValue(int column, int row) {
        return this.getSession().getMap().getGround(column, row);
    }

    /**
     * Takes the value of a cell as the value to paint.
     *
     * @param column the column
     * @param row    the row
     */
    @Override
    protected void pickValue(int column, int row) {
        this.getSession().getOptions().setGround(this.getSession().getMap().getGround(column, row));
    }

    /**
     * Tells whether a value is the one the tool paints, so that a fill of a cell of that value changes nothing.
     *
     * @param value the value of a cell
     * @return {@code true} if the tool paints the value, {@code false} otherwise
     */
    @Override
    protected boolean paintsValue(int value) {
        return value == this.getSession().getOptions().getGround();
    }
}
