package org.fogofwarlabs.sc4j.smogfront.movement;

import org.jetbrains.annotations.NotNull;

import java.util.Arrays;

/**
 * Searches the path of a unit of a size over a {@link ClearanceGrid}: a route over the coarse cells first, then the way inside a corridor around
 * that route over the fine cells, then straight legs.
 * <p>
 * The route is an A* search over the coarse cells whose largest clearance reaches the unit's requirement; a step into a coarse cell that leaves
 * less than {@value #WIDE_ROOM} fine cells of room beyond the requirement costs {@value #NARROW_COST} more per {@value #STRAIGHT_COST} of
 * length, so that a route through a wide passage is taken when one exists. The way is an A* search over the fine cells of at least the
 * requirement in the coarse cells of the route and their neighbours up to a reach that grows with the requirement; a step into a fine cell at
 * the requirement or one above it costs more, so that the way keeps off walls where it can. A diagonal step never cuts the corner of a cell
 * below the requirement. When the corridor holds no way, the way is searched over the whole grid up to {@value #NODE_LIMIT} cells. A search
 * that does not reach the goal ends at the cell it reached nearest to the goal.
 * <p>
 * String pulling: from the start, each leg goes on to the next cell of the way as long as the straight line there keeps to the requirement
 * ({@link ClearanceGrid#isSegmentClear}).
 * <p>
 * Determinism contract: a search depends only on the grid and its arguments; it visits neighbours in a fixed order, takes the cell with the
 * lowest total, then the lowest estimate, then the lowest index, draws no random value and allocates only when the grid is larger than every
 * grid before.
 */
final class ClearancePathSearch {
    /**
     * The cost of a straight step.
     */
    static final int STRAIGHT_COST = 10;
    /**
     * The cost of a diagonal step.
     */
    static final int DIAGONAL_COST = 14;
    /**
     * The extra cost of a step into a coarse cell without wide room.
     */
    static final int NARROW_COST = 8;
    /**
     * The room beyond the requirement, in fine cells, that makes a coarse cell wide.
     */
    static final int WIDE_ROOM = 4;
    /**
     * The most fine cells a search over the whole grid visits.
     */
    static final int NODE_LIMIT = 200_000;

    private static final int WALL_COST = 8;
    private static final int NEAR_WALL_COST = 3;
    private static final int GOAL_REACH = 12;
    private static final int START_REACH = 16;
    private static final int NO_PARENT = -1;

    private static final int COST_SHIFT = 40;
    private static final int ESTIMATE_SHIFT = 24;
    private static final long CELL_MASK = (1L << ESTIMATE_SHIFT) - 1;
    private static final long ESTIMATE_MASK = (1L << (COST_SHIFT - ESTIMATE_SHIFT)) - 1;

    private static final int @NotNull [] STEP_COLUMNS = {1, 0, -1, 0, 1, -1, -1, 1};
    private static final int @NotNull [] STEP_ROWS = {0, 1, 0, -1, 1, 1, -1, -1};
    private static final int STRAIGHT_STEPS = 4;

    private int @NotNull [] costs;
    private int @NotNull [] parents;
    private int @NotNull [] marks;
    private int @NotNull [] closedMarks;
    private int @NotNull [] corridor;
    private long @NotNull [] heap;
    private int heapSize;
    private int mark;

    private int @NotNull [] way;
    private int wayLength;

    private int @NotNull [] waypointX;
    private int @NotNull [] waypointY;
    private int waypointCount;
    private boolean complete;

    /**
     * Creates a {@link ClearancePathSearch} instance; its arrays grow to the first grid it searches.
     */
    ClearancePathSearch() {
        this.costs       = new int[0];
        this.parents     = new int[0];
        this.marks       = new int[0];
        this.closedMarks = new int[0];
        this.corridor    = new int[0];
        this.heap        = new long[0];
        this.heapSize    = 0;
        this.mark        = 0;

        this.way       = new int[0];
        this.wayLength = 0;

        this.waypointX     = new int[0];
        this.waypointY     = new int[0];
        this.waypointCount = 0;
        this.complete      = false;
    }

    /**
     * @return the number of waypoints of the last search
     */
    int getWaypointCount() {
        return this.waypointCount;
    }

    /**
     * @param index the index of a waypoint of the last search
     * @return the x coordinate of the waypoint
     */
    int getWaypointX(int index) {
        return this.waypointX[index];
    }

    /**
     * @param index the index of a waypoint of the last search
     * @return the y coordinate of the waypoint
     */
    int getWaypointY(int index) {
        return this.waypointY[index];
    }

    /**
     * @return {@code true} if the last search reached its goal cell, {@code false} if it ended at the cell nearest to it
     */
    boolean isComplete() {
        return this.complete;
    }


    /**
     * Searches the path of a unit from its position to a goal. The way starts at the fine cell of the position if it meets the requirement,
     * else at the nearest fine cell that does within {@value #START_REACH} rings, so that a unit on a structure or in a narrow place walks
     * out first. The goal cell is the fine cell of the goal if it meets the requirement, else the nearest fine cell that does within
     * {@value #GOAL_REACH} rings; the last waypoint is the goal itself if its fine cell meets the requirement, else the middle of the goal
     * cell. A way found may end short of the goal ({@link #isComplete()}).
     *
     * @param grid        the clearance of the unit's layer
     * @param startX      the x coordinate of the unit's position
     * @param startY      the y coordinate of the unit's position
     * @param goalX       the x coordinate of the goal
     * @param goalY       the y coordinate of the goal
     * @param requirement the clearance the unit needs
     * @return {@code true} if a way was found, {@code false} if no fine cell within reach of the position meets the requirement
     */
    boolean search(@NotNull ClearanceGrid grid, int startX, int startY, int goalX, int goalY, int requirement) {
        this.prepare(grid);

        int startCell = grid.findCell(startX, startY);
        int goalCell = grid.findCell(Math.clamp(goalX, 0, grid.getColumns() * grid.getFineSize() - 1),
                                     Math.clamp(goalY, 0, grid.getRows() * grid.getFineSize() - 1));

        this.waypointCount = 0;
        this.complete      = false;

        if (startCell < 0) {
            return false;
        }

        int start = grid.findNearestFit(startCell, requirement, START_REACH);

        if (start < 0) {
            return false;
        }

        int goal = grid.findNearestFit(goalCell, requirement, GOAL_REACH);
        boolean exactGoal = goal == goalCell;
        int target = goal >= 0 ? goal : goalCell;
        boolean routed = this.searchRoute(grid, start, target, requirement);
        int end = this.searchWay(grid, start, target, requirement, true);

        if (routed && end != target) {
            end = this.searchWay(grid, start, target, requirement, false);
        }

        this.complete = goal >= 0 && end == goal;

        int endX = this.complete && exactGoal ? goalX : grid.getCenterX(end);
        int endY = this.complete && exactGoal ? goalY : grid.getCenterY(end);

        this.collectWay(end);
        this.pull(grid, startX, startY, endX, endY, requirement);

        return true;
    }

    private void prepare(@NotNull ClearanceGrid grid) {
        int count = grid.getColumns() * grid.getRows();

        if (this.costs.length < count) {
            this.costs       = new int[count];
            this.parents     = new int[count];
            this.marks       = new int[count];
            this.closedMarks = new int[count];
            this.heap        = new long[count * 2];
            this.way         = new int[count];
            this.waypointX   = new int[count + 1];
            this.waypointY   = new int[count + 1];
        }

        if (this.corridor.length < grid.getCoarseColumns() * grid.getCoarseRows()) {
            this.corridor = new int[grid.getCoarseColumns() * grid.getCoarseRows()];
        }
    }

    /**
     * Searches the route over the coarse cells to the coarse cell of the goal, else to the coarse cell reached nearest to it, and marks the
     * corridor around the route.
     *
     * @return {@code true} if the route reaches the coarse cell of the goal, {@code false} otherwise
     */
    private boolean searchRoute(@NotNull ClearanceGrid grid, int start, int goal, int requirement) {
        int coarseColumns = grid.getCoarseColumns();
        int coarseRows = grid.getCoarseRows();
        int startCoarse = grid.findCoarseCell(start);
        int goalCoarse = grid.findCoarseCell(goal);
        int routeMark = this.nextMark();

        this.heapSize = 0;

        this.costs[startCoarse]   = 0;
        this.parents[startCoarse] = NO_PARENT;
        this.marks[startCoarse]   = routeMark;

        int startEstimate = this.estimate(startCoarse % coarseColumns, startCoarse / coarseColumns,
                                          goalCoarse % coarseColumns, goalCoarse / coarseColumns);

        this.push(startEstimate, startEstimate, startCoarse);

        int best = startCoarse;
        int bestEstimate = Integer.MAX_VALUE;

        while (this.heapSize > 0) {
            long entry = this.pop();
            int cell = (int) (entry & CELL_MASK);
            int estimateOfCell = (int) ((entry >>> ESTIMATE_SHIFT) & ESTIMATE_MASK);

            if (this.closedMarks[cell] == routeMark) {
                continue;
            }

            this.closedMarks[cell] = routeMark;

            if (estimateOfCell < bestEstimate || estimateOfCell == bestEstimate && cell < best) {
                best         = cell;
                bestEstimate = estimateOfCell;
            }

            if (cell == goalCoarse) {
                break;
            }

            int column = cell % coarseColumns;
            int row = cell / coarseColumns;

            for (int step = 0; step < STEP_COLUMNS.length; step++) {
                int nextColumn = column + STEP_COLUMNS[step];
                int nextRow = row + STEP_ROWS[step];

                if (nextColumn < 0 || nextRow < 0 || nextColumn >= coarseColumns || nextRow >= coarseRows) {
                    continue;
                }

                int next = nextRow * coarseColumns + nextColumn;
                int room = grid.getCoarseClearance(next);

                if (room < requirement || this.closedMarks[next] == routeMark || step >= STRAIGHT_STEPS &&
                                                                                 (grid.getCoarseClearance(row * coarseColumns + nextColumn) < requirement ||
                                                                                  grid.getCoarseClearance(nextRow * coarseColumns + column) < requirement)) {
                    continue;
                }

                int stepCost = step < STRAIGHT_STEPS ? STRAIGHT_COST : DIAGONAL_COST;
                int cost = this.costs[cell] + stepCost + (room < requirement + WIDE_ROOM ? NARROW_COST * stepCost / STRAIGHT_COST : 0);

                if (this.marks[next] != routeMark || cost < this.costs[next]) {
                    int estimate = this.estimate(nextColumn, nextRow, goalCoarse % coarseColumns, goalCoarse / coarseColumns);

                    this.marks[next]   = routeMark;
                    this.costs[next]   = cost;
                    this.parents[next] = cell;
                    this.push(cost + estimate, estimate, next);
                }
            }
        }

        int corridorMark = this.nextMark();
        int reach = 1 + (requirement + ClearanceGrid.COARSE_CELLS - 1) / ClearanceGrid.COARSE_CELLS;

        for (int cell = best; cell != NO_PARENT; cell = this.parents[cell]) {
            int column = cell % coarseColumns;
            int row = cell / coarseColumns;

            for (int otherRow = Math.max(0, row - reach); otherRow <= Math.min(coarseRows - 1, row + reach); otherRow++) {
                for (int otherColumn = Math.max(0, column - reach); otherColumn <= Math.min(coarseColumns - 1, column + reach); otherColumn++) {
                    this.corridor[otherRow * coarseColumns + otherColumn] = corridorMark;
                }
            }
        }

        return best == goalCoarse;
    }

    /**
     * Searches the way over the fine cells from a start cell to a goal cell, inside the corridor or over the whole grid up to the node limit.
     *
     * @return the goal cell if the way reaches it, else the visited cell nearest to it
     */
    private int searchWay(@NotNull ClearanceGrid grid, int start, int goal, int requirement, boolean inCorridor) {
        int columns = grid.getColumns();
        int rows = grid.getRows();
        int goalColumn = goal % columns;
        int goalRow = goal / columns;
        int wayMark = this.nextMark();
        int corridorMark = this.mark - 1;
        int best = start;
        int bestEstimate = this.estimate(start % columns, start / columns, goalColumn, goalRow);
        int expanded = 0;

        this.heapSize = 0;

        this.costs[start]   = 0;
        this.parents[start] = NO_PARENT;
        this.marks[start]   = wayMark;
        this.push(bestEstimate, bestEstimate, start);

        while (this.heapSize > 0 && expanded < NODE_LIMIT) {
            long entry = this.pop();
            int cell = (int) (entry & CELL_MASK);

            if (this.closedMarks[cell] == wayMark) {
                continue;
            }

            this.closedMarks[cell] = wayMark;
            expanded++;

            int estimateOfCell = (int) ((entry >>> ESTIMATE_SHIFT) & ESTIMATE_MASK);

            if (estimateOfCell < bestEstimate || estimateOfCell == bestEstimate && cell < best) {
                best         = cell;
                bestEstimate = estimateOfCell;
            }

            if (cell == goal) {
                break;
            }

            int column = cell % columns;
            int row = cell / columns;

            for (int step = 0; step < STEP_COLUMNS.length; step++) {
                int nextColumn = column + STEP_COLUMNS[step];
                int nextRow = row + STEP_ROWS[step];

                if (nextColumn < 0 || nextRow < 0 || nextColumn >= columns || nextRow >= rows) {
                    continue;
                }

                int next = nextRow * columns + nextColumn;
                int room = grid.getClearance(next);

                if (room < requirement || this.closedMarks[next] == wayMark ||
                    inCorridor && this.corridor[grid.findCoarseCell(next)] != corridorMark || step >= STRAIGHT_STEPS &&
                                                                                              (grid.getClearance(row * columns + nextColumn) < requirement || grid.getClearance(nextRow * columns + column) < requirement)) {
                    continue;
                }

                int stepCost = step < STRAIGHT_STEPS ? STRAIGHT_COST : DIAGONAL_COST;
                int cost = this.costs[cell] + stepCost + (room == requirement ? WALL_COST : room == requirement + 1 ? NEAR_WALL_COST : 0);

                if (this.marks[next] != wayMark || cost < this.costs[next]) {
                    int estimate = this.estimate(nextColumn, nextRow, goalColumn, goalRow);

                    this.marks[next]   = wayMark;
                    this.costs[next]   = cost;
                    this.parents[next] = cell;
                    this.push(cost + estimate, estimate, next);
                }
            }
        }

        return best;
    }

    private void collectWay(int end) {
        int length = 0;

        for (int cell = end; cell != NO_PARENT; cell = this.parents[cell]) {
            this.way[length++] = cell;
        }

        for (int index = 0; index < length / 2; index++) {
            int swap = this.way[index];

            this.way[index]              = this.way[length - 1 - index];
            this.way[length - 1 - index] = swap;
        }

        this.wayLength = length;
    }

    /**
     * Pulls the way into straight legs from the start position to the end point.
     */
    private void pull(@NotNull ClearanceGrid grid, int startX, int startY, int endX, int endY, int requirement) {
        int anchorX = startX;
        int anchorY = startY;
        int count = 0;

        for (int index = 1; index < this.wayLength; index++) {
            boolean last = index == this.wayLength - 1;
            int x = last ? endX : grid.getCenterX(this.way[index]);
            int y = last ? endY : grid.getCenterY(this.way[index]);

            if (grid.isSegmentClear(anchorX, anchorY, x, y, requirement)) {
                continue;
            }

            int previous = this.way[index - 1];

            anchorX = grid.getCenterX(previous);
            anchorY = grid.getCenterY(previous);

            this.waypointX[count] = anchorX;
            this.waypointY[count] = anchorY;
            count++;
        }

        this.waypointX[count] = endX;
        this.waypointY[count] = endY;

        this.waypointCount = count + 1;
    }

    private int estimate(int column, int row, int goalColumn, int goalRow) {
        int distanceX = Math.abs(goalColumn - column);
        int distanceY = Math.abs(goalRow - row);

        return STRAIGHT_COST * Math.max(distanceX, distanceY) + (DIAGONAL_COST - STRAIGHT_COST) * Math.min(distanceX, distanceY);
    }

    private int nextMark() {
        this.mark++;

        if (this.mark == Integer.MAX_VALUE) {
            Arrays.fill(this.marks, 0);
            Arrays.fill(this.closedMarks, 0);
            Arrays.fill(this.corridor, 0);
            this.mark = 1;
        }

        return this.mark;
    }

    private void push(int total, int estimate, int cell) {
        long entry = (long) total << COST_SHIFT | (long) estimate << ESTIMATE_SHIFT | cell;
        int position = this.heapSize++;

        if (position >= this.heap.length) {
            this.heap = Arrays.copyOf(this.heap, this.heap.length * 2 + 1);
        }

        while (position > 0) {
            int parent = (position - 1) / 2;

            if (this.heap[parent] <= entry) {
                break;
            }

            this.heap[position] = this.heap[parent];
            position            = parent;
        }

        this.heap[position] = entry;
    }

    private long pop() {
        long top = this.heap[0];
        long last = this.heap[--this.heapSize];
        int position = 0;

        while (true) {
            int child = 2 * position + 1;

            if (child >= this.heapSize) {
                break;
            }

            if (child + 1 < this.heapSize && this.heap[child + 1] < this.heap[child]) {
                child++;
            }

            if (this.heap[child] >= last) {
                break;
            }

            this.heap[position] = this.heap[child];
            position            = child;
        }

        if (this.heapSize > 0) {
            this.heap[position] = last;
        }

        return top;
    }
}
