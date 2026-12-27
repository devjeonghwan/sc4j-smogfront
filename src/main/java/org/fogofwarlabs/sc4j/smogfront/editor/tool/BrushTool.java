package org.fogofwarlabs.sc4j.smogfront.editor.tool;

import org.fogofwarlabs.sc4j.engine.client.input.Key;
import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.smogfront.editor.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Paints values into the cells of the map in the way the options choose ({@link PaintMode}): with the brush where the pointer goes, the brush
 * along a straight line, a rectangle, the connected cells of one value, or takes the value of a cell to paint with. A drag of the brush paints
 * along the line from the last painted cell so that a fast drag leaves no gaps; a line or a rectangle shows where it paints until the release.
 * Every painted cell is painted at its images of the chosen symmetry too, and the release records the stroke as one step of the history. The
 * bracket keys make the brush smaller and larger.
 */
public abstract class BrushTool extends MapTool {
    private static final int MOST_FILLED_CELLS = 1 << 16;

    private CellEdit.@Nullable Builder stroke;
    private boolean pressed;

    private int pressColumn;
    private int pressRow;
    private int lastColumn;
    private int lastRow;

    private int pointerColumn;
    private int pointerRow;
    private boolean overMap;

    /**
     * Creates a {@link BrushTool} instance.
     *
     * @param session the session the tool works on
     */
    protected BrushTool(@NotNull EditorSession session) {
        super(session);

        this.stroke  = null;
        this.pressed = false;

        this.pressColumn = 0;
        this.pressRow    = 0;
        this.lastColumn  = 0;
        this.lastRow     = 0;

        this.pointerColumn = 0;
        this.pointerRow    = 0;
        this.overMap       = false;
    }


    /**
     * @return {@code true} while a press of the tool goes on, {@code false} otherwise
     */
    @Override
    public boolean isBusy() {
        return this.pressed;
    }


    /**
     * Paints the value of the tool into a cell of a stroke.
     *
     * @param stroke the stroke
     * @param column the column
     * @param row    the row
     */
    protected abstract void paintCell(CellEdit.@NotNull Builder stroke, int column, int row);

    /**
     * Finishes the painted cells of a rectangle, such as by laying their tiles. The default does nothing.
     *
     * @param stroke the stroke
     * @param left   the first column
     * @param top    the first row
     * @param right  the last column
     * @param bottom the last row
     */
    protected void finishCells(CellEdit.@NotNull Builder stroke, int left, int top, int right, int bottom) {
    }

    /**
     * Gives the value of a cell that a fill compares and a pick takes.
     *
     * @param column the column
     * @param row    the row
     * @return the value
     */
    protected abstract int readValue(int column, int row);

    /**
     * Takes the value of a cell as the value to paint.
     *
     * @param column the column
     * @param row    the row
     */
    protected abstract void pickValue(int column, int row);

    /**
     * Tells whether a value is the one the tool paints, so that a fill of a cell of that value changes nothing.
     *
     * @param value the value of a cell
     * @return {@code true} if the tool paints the value, {@code false} otherwise
     */
    protected abstract boolean paintsValue(int value);

    private int findColumn(@NotNull MapPointer pointer) {
        GridTopology grid = this.getSession().getMap().getTileGrid();

        return Math.clamp((int) Math.floor(pointer.getWorldX() / grid.getCellWidth()), 0, grid.getColumnCount() - 1);
    }

    private int findRow(@NotNull MapPointer pointer) {
        GridTopology grid = this.getSession().getMap().getTileGrid();

        return Math.clamp((int) Math.floor(pointer.getWorldY() / grid.getCellHeight()), 0, grid.getRowCount() - 1);
    }

    private @NotNull PaintMode getMode() {
        return this.getSession().getOptions().getPaintMode();
    }

    /**
     * Takes a left press on the map.
     *
     * @param pointer the pointer
     */
    @Override
    public void press(@NotNull MapPointer pointer) {
        int column = this.findColumn(pointer);
        int row = this.findRow(pointer);

        this.hover(pointer);

        this.pressed     = true;
        this.pressColumn = column;
        this.pressRow    = row;
        this.lastColumn  = column;
        this.lastRow     = row;

        switch (this.getMode()) {
            case BRUSH -> {
                this.stroke = new CellEdit.Builder(this.getSession().getMap());

                this.paintBrush(column, row);
                this.getSession().reportCellsChanged();
            }
            case FILL -> {
                this.stroke = new CellEdit.Builder(this.getSession().getMap());

                this.fill(column, row);
                this.finish();
            }
            case PICK -> {
                this.pickValue(column, row);
                this.pressed = false;
            }
            case LINE, RECTANGLE -> {
            }
        }
    }

    /**
     * Takes a move of the pointer while the left button that pressed on the map is held.
     *
     * @param pointer the pointer
     */
    @Override
    public void drag(@NotNull MapPointer pointer) {
        int column = this.findColumn(pointer);
        int row = this.findRow(pointer);

        this.hover(pointer);

        if (this.getMode() != PaintMode.BRUSH || this.stroke == null) {
            this.lastColumn = column;
            this.lastRow    = row;

            return;
        }

        int steps = this.paintLine(this.lastColumn, this.lastRow, column, row, false);

        this.lastColumn = column;
        this.lastRow    = row;

        if (steps > 0) {
            this.getSession().reportCellsChanged();
        }
    }

    /**
     * Takes the release of the left button that pressed on the map.
     *
     * @param pointer the pointer
     */
    @Override
    public void release(@NotNull MapPointer pointer) {
        int column = this.findColumn(pointer);
        int row = this.findRow(pointer);

        if (this.pressed && (this.getMode() == PaintMode.LINE || this.getMode() == PaintMode.RECTANGLE)) {
            this.stroke = new CellEdit.Builder(this.getSession().getMap());

            if (this.getMode() == PaintMode.LINE) {
                this.paintLine(this.pressColumn, this.pressRow, column, row, true);
            } else {
                this.paintRectangle(this.pressColumn, this.pressRow, column, row);
            }
        }

        this.finish();
    }

    /**
     * Stops what a press began without finishing it, such as when the tool changes or Escape is pressed during a drag; what it changed so far
     * stays as one step of the history.
     */
    @Override
    public void cancel() {
        if (this.getMode() == PaintMode.LINE || this.getMode() == PaintMode.RECTANGLE) {
            this.stroke = null;
        }

        this.finish();
    }

    private void finish() {
        CellEdit.Builder edit = this.stroke;

        this.stroke  = null;
        this.pressed = false;

        if (edit != null && !edit.isEmpty()) {
            this.getSession().addEdit(edit.build());
        }
    }

    /**
     * Paints the brush at each cell of the line between two cells, the first cell too if asked.
     *
     * @return the number of steps along the line
     */
    private int paintLine(int fromColumn, int fromRow, int toColumn, int toRow, boolean first) {
        int steps = Math.max(Math.abs(toColumn - fromColumn), Math.abs(toRow - fromRow));

        for (int step = first ? 0 : 1; step <= steps; step++) {
            int column = steps == 0 ? fromColumn : fromColumn + Math.round((float) (toColumn - fromColumn) * step / steps);
            int row = steps == 0 ? fromRow : fromRow + Math.round((float) (toRow - fromRow) * step / steps);

            this.paintBrush(column, row);
        }

        return steps;
    }

    private void paintBrush(int column, int row) {
        EditorOptions options = this.getSession().getOptions();
        int size = options.getBrushSize();
        BrushShape shape = options.getBrushShape();
        int left = column - (size - 1) / 2;
        int top = row - (size - 1) / 2;

        for (int brushRow = 0; brushRow < size; brushRow++) {
            for (int brushColumn = 0; brushColumn < size; brushColumn++) {
                if (shape.covers(size, brushColumn, brushRow)) {
                    this.paintImages(left + brushColumn, top + brushRow);
                }
            }
        }

        this.finishImages(left, top, left + size - 1, top + size - 1);
    }

    private void paintRectangle(int fromColumn, int fromRow, int toColumn, int toRow) {
        int left = Math.min(fromColumn, toColumn);
        int top = Math.min(fromRow, toRow);
        int right = Math.max(fromColumn, toColumn);
        int bottom = Math.max(fromRow, toRow);

        for (int row = top; row <= bottom; row++) {
            for (int column = left; column <= right; column++) {
                this.paintImages(column, row);
            }
        }

        this.finishImages(left, top, right, bottom);
    }

    /**
     * Paints the cells connected to a cell by sides that have the cell's value, and their images, up to {@value #MOST_FILLED_CELLS} cells.
     */
    private void fill(int column, int row) {
        GridTopology grid = this.getSession().getMap().getTileGrid();
        int columns = grid.getColumnCount();
        int rows = grid.getRowCount();
        int value = this.readValue(column, row);
        boolean[] seen = new boolean[columns * rows];
        Deque<Integer> open = new ArrayDeque<>();
        int left = column;
        int top = row;
        int right = column;
        int bottom = row;
        int filled = 0;

        if (this.paintsValue(value)) {
            return;
        }

        seen[row * columns + column] = true;
        open.push(row * columns + column);

        while (!open.isEmpty() && filled < MOST_FILLED_CELLS) {
            int cell = open.pop();
            int cellColumn = cell % columns;
            int cellRow = cell / columns;

            this.paintImages(cellColumn, cellRow);
            filled++;

            left   = Math.min(left, cellColumn);
            top    = Math.min(top, cellRow);
            right  = Math.max(right, cellColumn);
            bottom = Math.max(bottom, cellRow);

            int[][] sides = {{cellColumn - 1, cellRow}, {cellColumn + 1, cellRow}, {cellColumn, cellRow - 1}, {cellColumn, cellRow + 1}};

            for (int[] side : sides) {
                if (side[0] >= 0 && side[0] < columns && side[1] >= 0 && side[1] < rows && !seen[side[1] * columns + side[0]] &&
                    this.readValue(side[0], side[1]) == value) {
                    seen[side[1] * columns + side[0]] = true;
                    open.push(side[1] * columns + side[0]);
                }
            }
        }

        this.finishImages(left, top, right, bottom);
    }

    private void paintImages(int column, int row) {
        CellEdit.Builder edit = this.stroke;
        GridTopology grid = this.getSession().getMap().getTileGrid();
        Symmetry symmetry = this.getSession().getOptions().getSymmetry();
        int columns = grid.getColumnCount();
        int rows = grid.getRowCount();

        if (edit == null) {
            return;
        }

        for (int image = 0; image < symmetry.getImageCount(columns, rows); image++) {
            int[] cell = symmetry.findCellImage(image, column, row, columns, rows);

            if (cell[0] >= 0 && cell[0] < columns && cell[1] >= 0 && cell[1] < rows) {
                this.paintCell(edit, cell[0], cell[1]);
            }
        }
    }

    private void finishImages(int left, int top, int right, int bottom) {
        CellEdit.Builder edit = this.stroke;
        GridTopology grid = this.getSession().getMap().getTileGrid();
        Symmetry symmetry = this.getSession().getOptions().getSymmetry();
        int columns = grid.getColumnCount();
        int rows = grid.getRowCount();

        if (edit == null) {
            return;
        }

        for (int image = 0; image < symmetry.getImageCount(columns, rows); image++) {
            int[] first = symmetry.findCellImage(image, left, top, columns, rows);
            int[] last = symmetry.findCellImage(image, right, bottom, columns, rows);
            int imageLeft = Math.max(0, Math.min(first[0], last[0]));
            int imageTop = Math.max(0, Math.min(first[1], last[1]));
            int imageRight = Math.min(columns - 1, Math.max(first[0], last[0]));
            int imageBottom = Math.min(rows - 1, Math.max(first[1], last[1]));

            if (imageLeft <= imageRight && imageTop <= imageBottom) {
                this.finishCells(edit, imageLeft, imageTop, imageRight, imageBottom);
            }
        }
    }

    /**
     * Takes a move of the pointer over the map while no button is held, or its leaving of the map.
     *
     * @param pointer the pointer, or {@code null} once it left the map
     */
    @Override
    public void hover(@Nullable MapPointer pointer) {
        this.overMap = pointer != null;

        if (pointer != null) {
            this.pointerColumn = this.findColumn(pointer);
            this.pointerRow    = this.findRow(pointer);
        }
    }

    /**
     * Takes a key the workspace did not use: the bracket keys make the brush smaller and larger.
     *
     * @param key     the key
     * @param shift   whether a shift key is held
     * @param control whether a control key is held
     * @return {@code true} if the tool used the key, {@code false} otherwise
     */
    @Override
    public boolean handleKey(@NotNull Key key, boolean shift, boolean control) {
        EditorOptions options = this.getSession().getOptions();

        switch (key) {
            case LEFT_BRACKET -> options.setBrushSize(options.getBrushSize() - 1);
            case RIGHT_BRACKET -> options.setBrushSize(options.getBrushSize() + 1);
            default -> {
                return false;
            }
        }

        return true;
    }

    /**
     * Sets the tool's marks of the map view where the tool paints: the cells under the brush, the line or the rectangle being drawn, or the cell a
     * fill or a pick starts at, and their images.
     *
     * @param marks the marks, cleared before
     */
    @Override
    public void mark(EditorView.@NotNull Marks marks) {
        if (!this.overMap && !this.pressed) {
            return;
        }

        EditorOptions options = this.getSession().getOptions();
        int size = options.getBrushSize();
        PaintMode mode = options.getPaintMode();

        if (mode == PaintMode.RECTANGLE && this.pressed) {
            this.markImages(marks, Math.min(this.pressColumn, this.lastColumn), Math.min(this.pressRow, this.lastRow),
                            Math.max(this.pressColumn, this.lastColumn), Math.max(this.pressRow, this.lastRow));
        } else if (mode == PaintMode.LINE && this.pressed) {
            int steps = Math.max(Math.abs(this.lastColumn - this.pressColumn), Math.abs(this.lastRow - this.pressRow));

            for (int step = 0; step <= steps; step++) {
                int column = steps == 0 ? this.pressColumn
                                        : this.pressColumn + Math.round((float) (this.lastColumn - this.pressColumn) * step / steps);
                int row = steps == 0 ? this.pressRow : this.pressRow + Math.round((float) (this.lastRow - this.pressRow) * step / steps);

                this.markBrush(marks, column, row, size, options.getBrushShape());
            }
        } else if (mode == PaintMode.FILL || mode == PaintMode.PICK) {
            this.markImages(marks, this.pointerColumn, this.pointerRow, this.pointerColumn, this.pointerRow);
        } else {
            this.markBrush(marks, this.pointerColumn, this.pointerRow, size, options.getBrushShape());
        }
    }

    private void markBrush(EditorView.@NotNull Marks marks, int column, int row, int size, @NotNull BrushShape shape) {
        int left = column - (size - 1) / 2;
        int top = row - (size - 1) / 2;

        for (int brushRow = 0; brushRow < size; brushRow++) {
            int first = -1;

            for (int brushColumn = 0; brushColumn <= size; brushColumn++) {
                boolean covered = brushColumn < size && shape.covers(size, brushColumn, brushRow);

                if (covered && first < 0) {
                    first = brushColumn;
                } else if (!covered && first >= 0) {
                    this.markImages(marks, left + first, top + brushRow, left + brushColumn - 1, top + brushRow);
                    first = -1;
                }
            }
        }
    }

    private void markImages(EditorView.@NotNull Marks marks, int left, int top, int right, int bottom) {
        GridTopology grid = this.getSession().getMap().getTileGrid();
        Symmetry symmetry = this.getSession().getOptions().getSymmetry();
        int columns = grid.getColumnCount();
        int rows = grid.getRowCount();

        for (int image = 0; image < symmetry.getImageCount(columns, rows); image++) {
            int[] first = symmetry.findCellImage(image, left, top, columns, rows);
            int[] last = symmetry.findCellImage(image, right, bottom, columns, rows);

            marks.addCells(Math.min(first[0], last[0]), Math.min(first[1], last[1]), Math.max(first[0], last[0]), Math.max(first[1], last[1]));
        }
    }
}
