package org.fogofwarlabs.sc4j.smogfront.movement;

import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.math.MutablePoint;
import org.fogofwarlabs.sc4j.engine.spatial.UnitBounds;
import org.fogofwarlabs.sc4j.engine.spatial.UnitList;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;

/**
 * Searches the first point of a short way for a ground unit past the units and structures around it.
 * <p>
 * The search runs over a square lattice of positions a step apart, a number of positions in each direction around the unit. A position is
 * open when the unit's box there overlaps none of the given obstacles by more than the edge they touch at and lies on passable ground
 * ({@link BoxPathfindingSystem#isOnPassableGround}); the unit's own position is open. A best-first search with straight steps of
 * {@value #STRAIGHT_COST} and diagonal steps of {@value #DIAGONAL_COST}, which never cut the corner of a closed position, goes from the unit
 * to the open position nearest to the goal. Its way is shortened to the farthest position of the way the unit sees in a straight line over
 * open positions, which is the point found. A way that does not reach the goal counts only when it ends the gain of the search nearer to the
 * goal than the unit stands.
 * <p>
 * Determinism contract: the search draws no random value, visits the neighbours of a position in a fixed order, takes the position with the
 * lowest estimate and then the lowest index first, and allocates nothing after creation.
 */
final class LocalWaySearch {
    /**
     * The cost of a straight step.
     */
    static final int STRAIGHT_COST = 10;
    /**
     * The cost of a diagonal step.
     */
    static final int DIAGONAL_COST = 14;

    private static final int UNSEEN = Integer.MAX_VALUE;
    private static final int NONE = -1;

    private static final int @NotNull [] NEIGHBOUR_COLUMNS = {1, 0, -1, 0, 1, -1, -1, 1};
    private static final int @NotNull [] NEIGHBOUR_ROWS = {0, 1, 0, -1, 1, 1, -1, -1};
    private static final int STRAIGHT_NEIGHBOURS = 4;
    private static final int THIRD = 3;
    private static final int TOUCH = 1;

    private final int step;
    private final int reach;
    private final int gain;
    private final int side;
    private final int positions;

    private final boolean @NotNull [] closed;
    private final boolean @NotNull [] done;
    private final int @NotNull [] costs;
    private final int @NotNull [] parents;
    private final int @NotNull [] heap;
    private final int @NotNull [] heapKeys;
    private int heapSize;

    private boolean goalInSight;

    /**
     * Creates a {@link LocalWaySearch} instance.
     *
     * @param step  the distance in world units between two positions of the lattice
     * @param reach the number of positions of the lattice in each direction from the unit
     * @param gain  the distance in world units by which the end of a way that does not reach the goal is nearer to the goal than the unit
     */
    LocalWaySearch(int step, int reach, int gain) {
        this.step      = step;
        this.reach     = reach;
        this.gain      = gain;
        this.side      = 2 * reach + 1;
        this.positions = this.side * this.side;

        this.closed   = new boolean[this.positions];
        this.done     = new boolean[this.positions];
        this.costs    = new int[this.positions];
        this.parents  = new int[this.positions];
        this.heap     = new int[this.positions * NEIGHBOUR_COLUMNS.length];
        this.heapKeys = new int[this.positions * NEIGHBOUR_COLUMNS.length];
        this.heapSize = 0;

        this.goalInSight = false;
    }

    /**
     * @return the distance in world units from the unit beyond the farthest position of the lattice in each direction
     */
    int getRange() {
        return (this.reach + 1) * this.step;
    }

    /**
     * Checks whether the point the last search found is the end of its way and lies within a step of the goal.
     *
     * @return {@code true} if the unit sees the goal from where it stood, {@code false} otherwise
     */
    boolean isGoalInSight() {
        return this.goalInSight;
    }

    /**
     * Searches the first point of a short way for a unit towards a goal. A way counts if it reaches the goal or ends at least the gain of the
     * search nearer to it.
     *
     * @param unit      the unit
     * @param bounds    the bounds of the units
     * @param box       the path finding that tells passable ground
     * @param obstacles the units the way keeps the unit's box off
     * @param goalX     the x coordinate of the goal
     * @param goalY     the y coordinate of the goal
     * @param point     receives the point
     * @return {@code true} if a way was found and its first point was written, {@code false} otherwise
     */
    boolean find(@NotNull Unit unit, @NotNull UnitBounds bounds, @NotNull BoxPathfindingSystem box,
                 @NotNull UnitList obstacles, int goalX, int goalY, @NotNull MutablePoint point) {
        int originX = unit.getPositionX() - this.reach * this.step;
        int originY = unit.getPositionY() - this.reach * this.step;
        int start = this.reach * this.side + this.reach;

        this.closeObstacles(unit, bounds, box, obstacles, originX, originY);
        this.closed[start] = false;

        int best = this.search(start, originX, originY, goalX, goalY);

        this.goalInSight = false;

        int remaining = this.estimate(best, originX, originY, goalX, goalY);

        if (best == start || remaining >= this.step && remaining > this.estimate(start, originX, originY, goalX, goalY) - this.gain) {
            return false;
        }

        int seen = best;

        for (int position = best; position != start; position = this.parents[position]) {
            if (this.isInSight(start, position)) {
                seen = position;
            }
        }

        point.set(originX + seen % this.side * this.step, originY + seen / this.side * this.step);

        this.goalInSight = seen == best && remaining < this.step;

        return true;
    }


    /**
     * Closes every position of the lattice at which the unit's box overlaps an obstacle or lies on ground that is not passable.
     */
    private void closeObstacles(@NotNull Unit unit, @NotNull UnitBounds bounds, @NotNull BoxPathfindingSystem box,
                                @NotNull UnitList obstacles, int originX, int originY) {
        int toLeft = unit.getPositionX() - bounds.getLeft(unit);
        int toTop = unit.getPositionY() - bounds.getTop(unit);
        int toRight = bounds.getRight(unit) - unit.getPositionX();
        int toBottom = bounds.getBottom(unit) - unit.getPositionY();

        for (int position = 0; position < this.positions; position++) {
            int x = originX + position % this.side * this.step;
            int y = originY + position / this.side * this.step;

            this.closed[position] = !box.isOnPassableGround(unit, x, y);
        }

        for (int index = 0; index < obstacles.size(); index++) {
            Unit obstacle = obstacles.get(index);
            int firstColumn = Math.max(0, Math.floorDiv(bounds.getLeft(obstacle) + TOUCH - toRight - originX + this.step - 1, this.step));
            int lastColumn = Math.min(this.side - 1, Math.floorDiv(bounds.getRight(obstacle) - TOUCH + toLeft - originX, this.step));
            int firstRow = Math.max(0, Math.floorDiv(bounds.getTop(obstacle) + TOUCH - toBottom - originY + this.step - 1, this.step));
            int lastRow = Math.min(this.side - 1, Math.floorDiv(bounds.getBottom(obstacle) - TOUCH + toTop - originY, this.step));

            for (int row = firstRow; row <= lastRow; row++) {
                for (int column = firstColumn; column <= lastColumn; column++) {
                    this.closed[row * this.side + column] = true;
                }
            }
        }
    }

    /**
     * Runs the best-first search from the start position over the open positions.
     *
     * @return the reached position nearest to the goal, of two equally near the one reached at the lower cost
     */
    private int search(int start, int originX, int originY, int goalX, int goalY) {
        Arrays.fill(this.done, false);
        Arrays.fill(this.costs, UNSEEN);

        this.heapSize       = 0;
        this.costs[start]   = 0;
        this.parents[start] = NONE;
        this.push(start, this.estimate(start, originX, originY, goalX, goalY));

        int best = start;
        int bestEstimate = this.estimate(start, originX, originY, goalX, goalY);

        while (this.heapSize > 0) {
            int position = this.pop();

            if (this.done[position]) {
                continue;
            }

            this.done[position] = true;

            int remaining = this.estimate(position, originX, originY, goalX, goalY);

            if (remaining < bestEstimate || remaining == bestEstimate && this.costs[position] < this.costs[best]) {
                best         = position;
                bestEstimate = remaining;
            }

            if (remaining == 0) {
                break;
            }

            this.expand(position, originX, originY, goalX, goalY);
        }

        return best;
    }

    /**
     * Reaches the open neighbours of a position; a diagonal step needs both straight neighbours beside it open.
     */
    private void expand(int position, int originX, int originY, int goalX, int goalY) {
        int column = position % this.side;
        int row = position / this.side;

        for (int neighbour = 0; neighbour < NEIGHBOUR_COLUMNS.length; neighbour++) {
            int nextColumn = column + NEIGHBOUR_COLUMNS[neighbour];
            int nextRow = row + NEIGHBOUR_ROWS[neighbour];

            if (nextColumn < 0 || nextColumn >= this.side || nextRow < 0 || nextRow >= this.side) {
                continue;
            }

            int next = nextRow * this.side + nextColumn;
            boolean diagonal = neighbour >= STRAIGHT_NEIGHBOURS;

            if (this.closed[next] || this.done[next] ||
                diagonal && (this.closed[row * this.side + nextColumn] || this.closed[nextRow * this.side + column])) {
                continue;
            }

            int cost = this.costs[position] + (diagonal ? DIAGONAL_COST : STRAIGHT_COST);

            if (cost < this.costs[next]) {
                this.costs[next]   = cost;
                this.parents[next] = position;
                this.push(next, cost + this.estimate(next, originX, originY, goalX, goalY) * STRAIGHT_COST / this.step);
            }
        }
    }

    /**
     * Returns the distance from a position to the goal in world units, as the larger of the two axes plus a third of the smaller.
     */
    private int estimate(int position, int originX, int originY, int goalX, int goalY) {
        int distanceX = Math.abs(goalX - (originX + position % this.side * this.step));
        int distanceY = Math.abs(goalY - (originY + position / this.side * this.step));

        return Math.max(distanceX, distanceY) + Math.min(distanceX, distanceY) / THIRD;
    }

    /**
     * Checks whether every lattice position the straight line between two positions passes is open.
     */
    private boolean isInSight(int from, int to) {
        int fromColumn = from % this.side;
        int fromRow = from / this.side;
        int changeColumn = to % this.side - fromColumn;
        int changeRow = to / this.side - fromRow;
        int steps = Math.max(Math.abs(changeColumn), Math.abs(changeRow));

        for (int step = 1; step <= steps; step++) {
            int lowColumn = fromColumn + Math.floorDiv(changeColumn * step, steps);
            int lowRow = fromRow + Math.floorDiv(changeRow * step, steps);
            int highColumn = lowColumn + (Math.floorMod(changeColumn * step, steps) != 0 ? 1 : 0);
            int highRow = lowRow + (Math.floorMod(changeRow * step, steps) != 0 ? 1 : 0);

            if (this.closed[lowRow * this.side + lowColumn] || this.closed[lowRow * this.side + highColumn] ||
                this.closed[highRow * this.side + lowColumn] || this.closed[highRow * this.side + highColumn]) {
                return false;
            }
        }

        return true;
    }

    private void push(int position, int key) {
        int slot = this.heapSize++;

        while (slot > 0) {
            int parent = (slot - 1) / 2;

            if (!this.isBefore(position, key, this.heap[parent], this.heapKeys[parent])) {
                break;
            }

            this.heap[slot]     = this.heap[parent];
            this.heapKeys[slot] = this.heapKeys[parent];
            slot                = parent;
        }

        this.heap[slot]     = position;
        this.heapKeys[slot] = key;
    }

    private int pop() {
        int first = this.heap[0];
        int last = this.heap[--this.heapSize];
        int lastKey = this.heapKeys[this.heapSize];
        int slot = 0;

        while (true) {
            int child = 2 * slot + 1;

            if (child >= this.heapSize) {
                break;
            }

            if (child + 1 < this.heapSize && this.isBefore(this.heap[child + 1], this.heapKeys[child + 1], this.heap[child], this.heapKeys[child])) {
                child++;
            }

            if (!this.isBefore(this.heap[child], this.heapKeys[child], last, lastKey)) {
                break;
            }

            this.heap[slot]     = this.heap[child];
            this.heapKeys[slot] = this.heapKeys[child];
            slot                = child;
        }

        this.heap[slot]     = last;
        this.heapKeys[slot] = lastKey;

        return first;
    }

    private boolean isBefore(int position, int key, int other, int otherKey) {
        return key < otherKey || key == otherKey && position < other;
    }
}
