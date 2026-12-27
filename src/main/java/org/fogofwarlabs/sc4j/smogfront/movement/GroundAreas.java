package org.fogofwarlabs.sc4j.smogfront.movement;

import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;

/**
 * Holds which walk cells of one movement layer are connected, whatever the size of a unit: the areas of free walk cells that share an edge. A
 * walk cell is free when no fine cell of the {@link ClearanceGrid} under it is blocked. Two free cells that touch only at a corner are not
 * connected by it.
 * <p>
 * The areas are read again at the first query after the {@link ClearanceGrid} computed a clearance again.
 * <p>
 * Determinism contract: the answers depend only on the clearance; the areas draw no random value and allocate nothing after creation.
 */
final class GroundAreas {
    /**
     * The number of walk cells the search for the free walk cell nearest to a position visits at most.
     */
    static final int NEAREST_FREE_LIMIT = 4096;

    private static final int OUTSIDE = -1;
    private static final int BLOCKED = 0;
    private static final int UNREAD = -1;

    private final @NotNull GridTopology walkGrid;
    private final @NotNull ClearanceGrid clearance;
    private final int columns;
    private final int rows;

    private final int @NotNull [] areas;
    private int computeCount;

    private final int @NotNull [] queue;
    private final int @NotNull [] marks;
    private int mark;

    /**
     * Creates a {@link GroundAreas} instance over a clearance.
     *
     * @param walkGrid  the walk grid of the terrain, of square cells
     * @param clearance the clearance of the movement layer over the walk grid
     */
    GroundAreas(@NotNull GridTopology walkGrid, @NotNull ClearanceGrid clearance) {
        this.walkGrid  = walkGrid;
        this.clearance = clearance;
        this.columns   = walkGrid.getColumnCount();
        this.rows      = walkGrid.getRowCount();

        this.areas        = new int[this.columns * this.rows];
        this.computeCount = 0;

        this.queue = new int[this.columns * this.rows];
        this.marks = new int[this.columns * this.rows];
        this.mark  = 0;
    }

    /**
     * Checks whether the free walk cells nearest to two positions lie in the same area.
     *
     * @param fromX the x coordinate of the first position
     * @param fromY the y coordinate of the first position
     * @param toX   the x coordinate of the second position
     * @param toY   the y coordinate of the second position
     * @return {@code true} if both positions have a free walk cell near them and the cells are connected, {@code false} otherwise
     */
    boolean isConnected(int fromX, int fromY, int toX, int toY) {
        if (this.computeCount != this.clearance.getComputeCount()) {
            this.computeCount = this.clearance.getComputeCount();
            this.readAreas();
        }

        int start = this.findNearestFree(fromX, fromY);
        int goal = this.findNearestFree(toX, toY);

        return start != OUTSIDE && goal != OUTSIDE && this.areas[start] == this.areas[goal];
    }


    /**
     * Numbers the areas of the free walk cells in cell order.
     */
    private void readAreas() {
        int area = BLOCKED;

        for (int cell = 0; cell < this.areas.length; cell++) {
            this.areas[cell] = this.isFree(cell) ? UNREAD : BLOCKED;
        }

        for (int cell = 0; cell < this.areas.length; cell++) {
            if (this.areas[cell] == UNREAD) {
                area++;
                this.fillArea(cell, area);
            }
        }
    }

    /**
     * Gives the number of an area to a free walk cell and every free walk cell connected to it.
     */
    private void fillArea(int first, int area) {
        int head = 0;
        int tail = this.addToArea(first, area, 0);

        while (head < tail) {
            int cell = this.queue[head++];
            int column = cell % this.columns;

            if (column > 0) {
                tail = this.addToArea(cell - 1, area, tail);
            }

            if (column < this.columns - 1) {
                tail = this.addToArea(cell + 1, area, tail);
            }

            if (cell >= this.columns) {
                tail = this.addToArea(cell - this.columns, area, tail);
            }

            if (cell < this.areas.length - this.columns) {
                tail = this.addToArea(cell + this.columns, area, tail);
            }
        }
    }

    /**
     * Appends a walk cell to the queue and numbers it if it is free and has no number yet.
     *
     * @return the length of the queue afterwards
     */
    private int addToArea(int cell, int area, int tail) {
        if (this.areas[cell] != UNREAD) {
            return tail;
        }

        this.areas[cell] = area;
        this.queue[tail] = cell;

        return tail + 1;
    }

    /**
     * Checks whether no fine cell under a walk cell is blocked.
     */
    private boolean isFree(int cell) {
        int left = cell % this.columns * this.walkGrid.getCellWidth();
        int top = cell / this.columns * this.walkGrid.getCellHeight();
        int right = left + this.walkGrid.getCellWidth() - 1;
        int bottom = top + this.walkGrid.getCellHeight() - 1;
        int fineSize = this.clearance.getFineSize();

        for (int y = top; y <= bottom; y += fineSize) {
            for (int x = left; x <= right; x += fineSize) {
                if (this.clearance.getClearance(this.clearance.findCell(x, y)) == 0) {
                    return false;
                }
            }
        }

        return true;
    }

    /**
     * Finds the free walk cell nearest to a position: its own walk cell, or the first free one of a breadth-first search from it over the
     * neighbours of the walk grid. A position off the map starts from the nearest walk cell of the map.
     *
     * @return the index of the walk cell, or {@code -1} if none of the first {@value #NEAREST_FREE_LIMIT} visited cells touches a free one
     */
    private int findNearestFree(int x, int y) {
        int start = Math.clamp(this.walkGrid.findRow(x, y), 0, this.rows - 1) * this.columns +
                    Math.clamp(this.walkGrid.findColumn(x, y), 0, this.columns - 1);

        if (this.areas[start] != BLOCKED) {
            return start;
        }

        int head = 0;
        int tail = 0;

        if (this.mark == Integer.MAX_VALUE) {
            Arrays.fill(this.marks, 0);
            this.mark = 0;
        }

        this.mark++;

        this.marks[start]  = this.mark;
        this.queue[tail++] = start;

        while (head < tail && head < NEAREST_FREE_LIMIT) {
            int cell = this.queue[head++];
            int column = cell % this.columns;
            int row = cell / this.columns;

            for (int neighbour = 0; neighbour < this.walkGrid.getNeighbourCount(); neighbour++) {
                int nextColumn = this.walkGrid.getNeighbourColumn(column, row, neighbour);
                int nextRow = this.walkGrid.getNeighbourRow(column, row, neighbour);
                int next = nextRow * this.columns + nextColumn;

                if (!this.walkGrid.contains(nextColumn, nextRow) || this.marks[next] == this.mark) {
                    continue;
                }

                if (this.areas[next] != BLOCKED) {
                    return next;
                }

                this.marks[next]   = this.mark;
                this.queue[tail++] = next;
            }
        }

        return OUTSIDE;
    }
}
