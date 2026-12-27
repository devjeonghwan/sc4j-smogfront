package org.fogofwarlabs.sc4j.smogfront.editor.tool;

import org.fogofwarlabs.sc4j.smogfront.editor.*;
import org.jetbrains.annotations.NotNull;

/**
 * Paints the chosen level of the smog basins; level 0 clears the smog, and a pick takes the level of a cell.
 */
public final class SmogTool extends BrushTool {
    /**
     * Creates a {@link SmogTool} instance.
     *
     * @param session the session the tool works on
     */
    public SmogTool(@NotNull EditorSession session) {
        super(session);
    }


    /**
     * @return the tool this class does
     */
    @Override
    public @NotNull EditorTool getKind() {
        return EditorTool.SMOG;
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
        CellLayer smog = this.getSession().getMap().requireLayer(EditorMapCodec.SMOG_LAYER, EditorMapCodec.SMOG_LEVELS);

        stroke.setValue(smog, column, row, this.getSession().getOptions().getSmogLevel());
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
        CellLayer smog = this.getSession().getMap().findLayer(EditorMapCodec.SMOG_LAYER);

        return smog != null ? smog.get(column, row) : 0;
    }

    /**
     * Takes the value of a cell as the value to paint.
     *
     * @param column the column
     * @param row    the row
     */
    @Override
    protected void pickValue(int column, int row) {
        this.getSession().getOptions().setSmogLevel(this.readValue(column, row));
    }

    /**
     * Tells whether a value is the one the tool paints, so that a fill of a cell of that value changes nothing.
     *
     * @param value the value of a cell
     * @return {@code true} if the tool paints the value, {@code false} otherwise
     */
    @Override
    protected boolean paintsValue(int value) {
        return value == this.getSession().getOptions().getSmogLevel();
    }
}
