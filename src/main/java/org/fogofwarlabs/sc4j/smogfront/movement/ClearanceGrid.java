package org.fogofwarlabs.sc4j.smogfront.movement;

import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.engine.terrain.TerrainLayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Holds how much room the ground of one movement layer leaves around each point, on a fine grid of cells of {@value #FINE_SIZE} world
 * units, or of the walk cells where these do not fit a whole number of times into or around that size.
 * <p>
 * A fine cell is blocked when a walk cell under it is not passable for the layer or a structure box covers a part of it. The clearance of a
 * fine cell is the number of fine cells, counted in the larger of the two axes, from it to the nearest blocked fine cell or the edge of the
 * map, at most {@value #MAXIMUM_CLEARANCE}: {@code 0} for a blocked cell, {@code 1} for a cell beside one. A square box whose middle stands
 * in the middle of a fine cell of clearance {@code c} keeps {@code c * size - size / 2} world units of room on every side, where
 * {@code size} is the side of a fine cell. Each coarse cell of {@value #COARSE_CELLS} by {@value #COARSE_CELLS} fine cells keeps the largest
 * clearance of its fine cells, which the route search reads.
 * <p>
 * Changes are noted as rectangles and applied by {@link #update()}: only the cells within {@value #MAXIMUM_CLEARANCE} fine cells of a changed
 * cell are computed again, with the same result as a whole computation; more than {@value #FULL_UPDATE_CHANGES} changes between two updates
 * compute every cell again.
 * <p>
 * Determinism contract: the values depend only on the terrain and the structures; the grid draws no random value and allocates only when a
 * changed area is larger than every one before.
 */
final class ClearanceGrid {
    /**
     * The side of a fine cell in world units, where the walk cells allow it.
     */
    static final int FINE_SIZE = 8;
    /**
     * The number of fine cells along each side of a coarse cell.
     */
    static final int COARSE_CELLS = 4;
    /**
     * The largest clearance kept, in fine cells.
     */
    static final int MAXIMUM_CLEARANCE = 16;
    /**
     * The number of changes between two updates above which an update computes every cell.
     */
    static final int FULL_UPDATE_CHANGES = 32;

    private static final int RECT_VALUES = 4;

    private final @Nullable TerrainLayer passability;

    private final int walkSize;
    private final int walkColumns;
    private final int walkRows;

    private final int fineSize;
    private final int columns;
    private final int rows;
    private final int coarseColumns;
    private final int coarseRows;

    private final boolean @NotNull [] terrainBlocked;
    private final int @NotNull [] structureCounts;
    private final byte @NotNull [] clearances;
    private final byte @NotNull [] coarseClearances;

    private final int @NotNull [] changes;
    private int changeCount;
    private boolean wholeUpdate;
    private int computeCount;

    private byte @NotNull [] window;

    /**
     * Creates a {@link ClearanceGrid} instance over a walk grid without structures; {@link #update()} computes the clearance.
     *
     * @param walkGrid    the walk grid of the terrain, of square cells
     * @param passability the passability of the movement layer per walk cell, or {@code null} if the layer passes no cell
     */
    ClearanceGrid(@NotNull GridTopology walkGrid, @Nullable TerrainLayer passability) {
        this.passability = passability;

        this.walkSize    = walkGrid.getCellWidth();
        this.walkColumns = walkGrid.getColumnCount();
        this.walkRows    = walkGrid.getRowCount();

        this.fineSize      = this.walkSize % FINE_SIZE == 0 || FINE_SIZE % this.walkSize == 0 ? FINE_SIZE : this.walkSize;
        this.columns       = (this.walkColumns * this.walkSize + this.fineSize - 1) / this.fineSize;
        this.rows          = (this.walkRows * this.walkSize + this.fineSize - 1) / this.fineSize;
        this.coarseColumns = (this.columns + COARSE_CELLS - 1) / COARSE_CELLS;
        this.coarseRows    = (this.rows + COARSE_CELLS - 1) / COARSE_CELLS;

        this.terrainBlocked   = new boolean[this.columns * this.rows];
        this.structureCounts  = new int[this.columns * this.rows];
        this.clearances       = new byte[this.columns * this.rows];
        this.coarseClearances = new byte[this.coarseColumns * this.coarseRows];

        this.changes      = new int[FULL_UPDATE_CHANGES * RECT_VALUES];
        this.changeCount  = 0;
        this.wholeUpdate  = true;
        this.computeCount = 0;

        this.window = new byte[0];

        this.readTerrain(0, 0, this.walkColumns - 1, this.walkRows - 1);
    }

    /**
     * @return the side of a fine cell in world units
     */
    int getFineSize() {
        return this.fineSize;
    }

    /**
     * @return the number of fine cell columns
     */
    int getColumns() {
        return this.columns;
    }

    /**
     * @return the number of fine cell rows
     */
    int getRows() {
        return this.rows;
    }

    /**
     * @return the number of coarse cell columns
     */
    int getCoarseColumns() {
        return this.coarseColumns;
    }

    /**
     * @return the number of coarse cell rows
     */
    int getCoarseRows() {
        return this.coarseRows;
    }


    /**
     * @param cell the index of a fine cell
     * @return the index of the coarse cell that holds the fine cell
     */
    int findCoarseCell(int cell) {
        return cell / this.columns / COARSE_CELLS * this.coarseColumns + cell % this.columns / COARSE_CELLS;
    }

    /**
     * Returns the fine cell that holds a world position.
     *
     * @param x the x coordinate in world units
     * @param y the y coordinate in world units
     * @return the index of the fine cell, or {@code -1} if the position lies off the map
     */
    int findCell(int x, int y) {
        if (x < 0 || y < 0) {
            return -1;
        }

        int column = x / this.fineSize;
        int row = y / this.fineSize;

        return column < this.columns && row < this.rows ? row * this.columns + column : -1;
    }

    /**
     * @param cell the index of a fine cell
     * @return the x coordinate of the middle of the fine cell in world units
     */
    int getCenterX(int cell) {
        return cell % this.columns * this.fineSize + this.fineSize / 2;
    }

    /**
     * @param cell the index of a fine cell
     * @return the y coordinate of the middle of the fine cell in world units
     */
    int getCenterY(int cell) {
        return cell / this.columns * this.fineSize + this.fineSize / 2;
    }

    /**
     * @param cell the index of a fine cell, or {@code -1} for a position off the map
     * @return the clearance of the fine cell, {@code 0} off the map
     */
    int getClearance(int cell) {
        return cell >= 0 ? this.clearances[cell] : 0;
    }

    /**
     * @param coarseCell the index of a coarse cell
     * @return the largest clearance of the fine cells of the coarse cell
     */
    int getCoarseClearance(int coarseCell) {
        return this.coarseClearances[coarseCell];
    }

    /**
     * @return the number of updates that computed clearances again
     */
    int getComputeCount() {
        return this.computeCount;
    }

    /**
     * Returns the clearance a box needs: the smallest clearance whose fine cells keep the given room on every side of the box at their middle.
     *
     * @param extent the largest distance in world units from the position of a unit to an edge of its box
     * @param margin the room in world units the box keeps
     * @return the clearance, from {@code 1} to {@value #MAXIMUM_CLEARANCE}
     */
    int findRequirement(int extent, int margin) {
        int needed = extent + margin + this.fineSize / 2;

        return Math.clamp((needed + this.fineSize - 1) / this.fineSize, 1, MAXIMUM_CLEARANCE);
    }

    /**
     * Checks whether a straight walk between two world positions keeps to fine cells of a clearance. The line is sampled every half fine cell
     * after its start; in the fine cell of the start a clearance of {@code 1} is enough.
     *
     * @param fromX       the x coordinate of the start
     * @param fromY       the y coordinate of the start
     * @param toX         the x coordinate of the end
     * @param toY         the y coordinate of the end
     * @param requirement the smallest clearance of the fine cells walked through
     * @return {@code true} if every sample keeps to the clearance, {@code false} otherwise
     */
    boolean isSegmentClear(int fromX, int fromY, int toX, int toY, int requirement) {
        int changeX = toX - fromX;
        int changeY = toY - fromY;
        int sample = Math.max(1, this.fineSize / 2);
        int steps = (Math.max(Math.abs(changeX), Math.abs(changeY)) + sample - 1) / sample;
        int fromCell = this.findCell(fromX, fromY);

        for (int step = 1; step <= steps; step++) {
            int cell = this.findCell(fromX + (int) ((long) changeX * step / steps), fromY + (int) ((long) changeY * step / steps));

            if (this.getClearance(cell) < (cell == fromCell ? 1 : requirement)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Finds the fine cell nearest to a fine cell, by rings of fine cells around it, whose clearance is at least a requirement.
     *
     * @param cell        the index of the fine cell
     * @param requirement the clearance
     * @param reach       the most rings searched
     * @return the index of the first such fine cell of the innermost ring that has one, in row order, or {@code -1} if none was found
     */
    int findNearestFit(int cell, int requirement, int reach) {
        if (this.clearances[cell] >= requirement) {
            return cell;
        }

        int column = cell % this.columns;
        int row = cell / this.columns;

        for (int ring = 1; ring <= reach; ring++) {
            int found = -1;
            long nearest = Long.MAX_VALUE;

            for (int otherRow = row - ring; otherRow <= row + ring; otherRow++) {
                int step = Math.abs(otherRow - row) == ring ? 1 : 2 * ring;

                for (int otherColumn = column - ring; otherColumn <= column + ring; otherColumn += step) {
                    if (otherColumn < 0 || otherRow < 0 || otherColumn >= this.columns || otherRow >= this.rows) {
                        continue;
                    }

                    int other = otherRow * this.columns + otherColumn;
                    long distance = (long) (otherColumn - column) * (otherColumn - column) + (long) (otherRow - row) * (otherRow - row);

                    if (this.clearances[other] >= requirement && distance < nearest) {
                        nearest = distance;
                        found   = other;
                    }
                }
            }

            if (found >= 0) {
                return found;
            }
        }

        return -1;
    }

    /**
     * Adds a structure box: the fine cells it covers are blocked while a structure covers them.
     *
     * @param left   the left edge in world units, inclusive
     * @param top    the top edge in world units, inclusive
     * @param right  the right edge in world units, inclusive
     * @param bottom the bottom edge in world units, inclusive
     */
    void addStructure(int left, int top, int right, int bottom) {
        this.changeStructure(left, top, right, bottom, 1);
    }

    /**
     * Removes a structure box added with the same edges.
     *
     * @param left   the left edge in world units, inclusive
     * @param top    the top edge in world units, inclusive
     * @param right  the right edge in world units, inclusive
     * @param bottom the bottom edge in world units, inclusive
     */
    void removeStructure(int left, int top, int right, int bottom) {
        this.changeStructure(left, top, right, bottom, -1);
    }

    /**
     * Reads again which fine cells over a rectangle of walk cells the terrain blocks; {@link #update()} applies the change.
     *
     * @param firstColumn the first walk cell column
     * @param firstRow    the first walk cell row
     * @param lastColumn  the last walk cell column, inclusive
     * @param lastRow     the last walk cell row, inclusive
     */
    void readTerrain(int firstColumn, int firstRow, int lastColumn, int lastRow) {
        int firstFineColumn = Math.max(firstColumn, 0) * this.walkSize / this.fineSize;
        int firstFineRow = Math.max(firstRow, 0) * this.walkSize / this.fineSize;
        int lastFineColumn = Math.min((Math.min(lastColumn, this.walkColumns - 1) + 1) * this.walkSize - 1, this.columns * this.fineSize - 1) /
                             this.fineSize;
        int lastFineRow = Math.min((Math.min(lastRow, this.walkRows - 1) + 1) * this.walkSize - 1, this.rows * this.fineSize - 1) / this.fineSize;

        for (int row = firstFineRow; row <= lastFineRow; row++) {
            for (int column = firstFineColumn; column <= lastFineColumn; column++) {
                this.terrainBlocked[row * this.columns + column] = this.isTerrainBlocked(column, row);
            }
        }

        this.noteChange(firstFineColumn, firstFineRow, lastFineColumn, lastFineRow);
    }

    /**
     * Computes the clearance again around the changes noted since the last update; does nothing without changes.
     */
    void update() {
        if (this.wholeUpdate || this.changeCount > 0) {
            this.computeCount++;
        }

        if (this.wholeUpdate) {
            this.wholeUpdate = false;
            this.changeCount = 0;
            this.compute(0, 0, this.columns - 1, this.rows - 1);

            return;
        }

        for (int change = 0; change < this.changeCount; change++) {
            int offset = change * RECT_VALUES;

            this.compute(this.changes[offset], this.changes[offset + 1], this.changes[offset + 2], this.changes[offset + 3]);
        }

        this.changeCount = 0;
    }


    private void changeStructure(int left, int top, int right, int bottom, int change) {
        int firstColumn = Math.max(0, Math.floorDiv(left, this.fineSize));
        int firstRow = Math.max(0, Math.floorDiv(top, this.fineSize));
        int lastColumn = Math.min(this.columns - 1, Math.floorDiv(right, this.fineSize));
        int lastRow = Math.min(this.rows - 1, Math.floorDiv(bottom, this.fineSize));

        if (firstColumn > lastColumn || firstRow > lastRow) {
            return;
        }

        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                this.structureCounts[row * this.columns + column] += change;
            }
        }

        this.noteChange(firstColumn, firstRow, lastColumn, lastRow);
    }

    private void noteChange(int firstColumn, int firstRow, int lastColumn, int lastRow) {
        if (this.wholeUpdate) {
            return;
        }

        if (this.changeCount == FULL_UPDATE_CHANGES) {
            this.wholeUpdate = true;

            return;
        }

        int offset = this.changeCount * RECT_VALUES;

        this.changes[offset]     = firstColumn;
        this.changes[offset + 1] = firstRow;
        this.changes[offset + 2] = lastColumn;
        this.changes[offset + 3] = lastRow;
        this.changeCount++;
    }

    private boolean isTerrainBlocked(int column, int row) {
        if (this.passability == null) {
            return true;
        }

        int lastWalkColumn = Math.min(((column + 1) * this.fineSize - 1) / this.walkSize, this.walkColumns - 1);
        int lastWalkRow = Math.min(((row + 1) * this.fineSize - 1) / this.walkSize, this.walkRows - 1);

        for (int walkRow = row * this.fineSize / this.walkSize; walkRow <= lastWalkRow; walkRow++) {
            for (int walkColumn = column * this.fineSize / this.walkSize; walkColumn <= lastWalkColumn; walkColumn++) {
                if (!this.passability.isSet(walkColumn, walkRow)) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean isBlocked(int cell) {
        return this.terrainBlocked[cell] || this.structureCounts[cell] > 0;
    }

    /**
     * Computes the clearance of the cells within {@value #MAXIMUM_CLEARANCE} fine cells of a changed rectangle: a distance transform over the
     * rectangle grown by twice that, of which the inner part is written back.
     */
    private void compute(int firstColumn, int firstRow, int lastColumn, int lastRow) {
        int innerLeft = Math.max(0, firstColumn - MAXIMUM_CLEARANCE);
        int innerTop = Math.max(0, firstRow - MAXIMUM_CLEARANCE);
        int innerRight = Math.min(this.columns - 1, lastColumn + MAXIMUM_CLEARANCE);
        int innerBottom = Math.min(this.rows - 1, lastRow + MAXIMUM_CLEARANCE);
        int left = Math.max(0, innerLeft - MAXIMUM_CLEARANCE);
        int top = Math.max(0, innerTop - MAXIMUM_CLEARANCE);
        int right = Math.min(this.columns - 1, innerRight + MAXIMUM_CLEARANCE);
        int bottom = Math.min(this.rows - 1, innerBottom + MAXIMUM_CLEARANCE);
        int width = right - left + 1;
        int height = bottom - top + 1;

        if (this.window.length < width * height) {
            this.window = new byte[width * height];
        }

        byte[] values = this.window;

        for (int row = top; row <= bottom; row++) {
            for (int column = left; column <= right; column++) {
                int edge = Math.min(Math.min(column + 1, row + 1), Math.min(this.columns - column, this.rows - row));
                int clearance = this.isBlocked(row * this.columns + column) ? 0 : Math.min(edge, MAXIMUM_CLEARANCE);

                values[(row - top) * width + column - left] = (byte) clearance;
            }
        }

        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                int index = row * width + column;
                int value = values[index];

                if (column > 0) {
                    value = Math.min(value, values[index - 1] + 1);
                }

                if (row > 0) {
                    value = Math.min(value, values[index - width] + 1);

                    if (column > 0) {
                        value = Math.min(value, values[index - width - 1] + 1);
                    }

                    if (column < width - 1) {
                        value = Math.min(value, values[index - width + 1] + 1);
                    }
                }

                values[index] = (byte) value;
            }
        }

        for (int row = height - 1; row >= 0; row--) {
            for (int column = width - 1; column >= 0; column--) {
                int index = row * width + column;
                int value = values[index];

                if (column < width - 1) {
                    value = Math.min(value, values[index + 1] + 1);
                }

                if (row < height - 1) {
                    value = Math.min(value, values[index + width] + 1);

                    if (column < width - 1) {
                        value = Math.min(value, values[index + width + 1] + 1);
                    }

                    if (column > 0) {
                        value = Math.min(value, values[index + width - 1] + 1);
                    }
                }

                values[index] = (byte) value;
            }
        }

        for (int row = innerTop; row <= innerBottom; row++) {
            System.arraycopy(values, (row - top) * width + innerLeft - left,
                             this.clearances, row * this.columns + innerLeft, innerRight - innerLeft + 1);
        }

        this.updateCoarseClearances(innerLeft / COARSE_CELLS, innerTop / COARSE_CELLS, innerRight / COARSE_CELLS, innerBottom / COARSE_CELLS);
    }

    private void updateCoarseClearances(int firstColumn, int firstRow, int lastColumn, int lastRow) {
        for (int coarseRow = firstRow; coarseRow <= lastRow; coarseRow++) {
            for (int coarseColumn = firstColumn; coarseColumn <= lastColumn; coarseColumn++) {
                int largest = 0;
                int rowEnd = Math.min((coarseRow + 1) * COARSE_CELLS, this.rows);
                int columnEnd = Math.min((coarseColumn + 1) * COARSE_CELLS, this.columns);

                for (int row = coarseRow * COARSE_CELLS; row < rowEnd; row++) {
                    for (int column = coarseColumn * COARSE_CELLS; column < columnEnd; column++) {
                        largest = Math.max(largest, this.clearances[row * this.columns + column]);
                    }
                }

                this.coarseClearances[coarseRow * this.coarseColumns + coarseColumn] = (byte) largest;
            }
        }
    }
}
