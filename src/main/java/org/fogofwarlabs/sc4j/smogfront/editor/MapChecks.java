package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.engine.map.PreplacedUnit;
import org.fogofwarlabs.sc4j.engine.map.StartLocation;
import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Checks an edited map of the game for what makes a fair and playable map, as the game's map tools check its maps.
 * <ul>
 * <li>Symmetry: a map of two players is the same after half a turn, of four in both mirrors, of eight also in both diagonals: where units go
 * and build, the map objects, the starts and the smog basins.</li>
 * <li>Pockets: the ground an infantry unit can stand on is one piece.</li>
 * <li>Lanes: a packed Crawler and a lane of {@value #LANE} cells join every start and stack.</li>
 * <li>Base sites: a town hall stands at every start and keeps {@value #SPACING} cells to every husk; every other husk field has such a site
 * within {@value #HALL_SEARCH} cells of its middle that keeps {@value #HALL_MARGIN} cells to every map object, as the computer player
 * searches.</li>
 * </ul>
 * The checks run on the walk grid, {@value #WALK} walk cells along a cell: a walk cell is free when its ground is not
 * {@value BlankMapUtils#SUNKEN_GROUND} and no map object stands on it; its clearance is its distance in walk cells to the nearest walk cell that is
 * not free or to the map's edge, counted like the king moves on a chess board.
 */
public final class MapChecks {
    private static final int CELL = 32;
    private static final int WALK = 4;
    private static final double CENTER = 0.5;
    private static final @NotNull String BUILDABLE = ".prm";

    private static final @NotNull String HUSK = "husk";
    private static final @NotNull String VENT = "vent";
    private static final @NotNull String STACK = "stack";
    private static final @NotNull Map<@NotNull String, @NotNull Integer> SIZES = Map.of(HUSK, 3, VENT, 2, STACK, 3);

    private static final int CRAWLER = 12;
    private static final int INFANTRY = 3;
    private static final int LANE = 8;
    private static final int FIELD_REACH = 15;
    private static final int HALL = 5;
    private static final int SPACING = 3;
    private static final int HALL_SEARCH = 9;
    private static final int HALL_MARGIN = 2;
    private static final double PIECE_REACH = 6.5;
    private static final int FAR_GAP = Integer.MAX_VALUE / 2;

    private static final int FOUR_PLAYERS = 4;
    private static final int EIGHT_PLAYERS = 8;

    /**
     * Holds the result of one check.
     */
    public static final class Result {
        private final @NotNull EditorText name;
        private final boolean passed;
        private final @NotNull EditorText detail;
        private final @NotNull List<@NotNull EditorText> parts;
        private final @NotNull Object @NotNull [] values;

        private float @Nullable [] place;

        private Result(@NotNull EditorText name, boolean passed, @NotNull EditorText detail, @NotNull List<@NotNull EditorText> parts,
                       @NotNull Object @NotNull ... values) {
            this.name   = name;
            this.passed = passed;
            this.detail = detail;
            this.parts  = List.copyOf(parts);
            this.values = values;
            this.place  = null;
        }

        /**
         * @return the name of the check
         */
        public @NotNull EditorText getName() {
            return this.name;
        }

        /**
         * @return {@code true} if the map passes the check, {@code false} otherwise
         */
        public boolean isPassed() {
            return this.passed;
        }

        /**
         * Returns a place on the map that shows the problem, such as a start that a lane does not reach.
         *
         * @return the world x and y of the place, or {@code null} for none
         */
        public float @Nullable [] getPlace() {
            return this.place != null ? this.place.clone() : null;
        }

        /**
         * Returns the shown detail of the result.
         *
         * @param texts the editor's texts
         * @return the detail
         */
        public @NotNull String getDetail(@NotNull EditorTexts texts) {
            if (this.parts.isEmpty()) {
                return texts.format(this.detail, this.values);
            }

            List<String> names = new ArrayList<>(this.parts.size());

            for (EditorText part : this.parts) {
                names.add(texts.get(part));
            }

            return texts.format(this.detail, String.join(", ", names));
        }

        private @NotNull Result at(double x, double y) {
            this.place = new float[]{(float) x, (float) y};

            return this;
        }
    }


    /**
     * Holds a map object the checks know: a husk, a vent or a stack, at its world position.
     */
    private static final class PlacedObject {
        private final @NotNull String kind;
        private final int x;
        private final int y;
        private final int amount;

        private PlacedObject(@NotNull String kind, int x, int y, int amount) {
            this.kind   = kind;
            this.x      = x;
            this.y      = y;
            this.amount = amount;
        }

        /**
         * Finds the cells the object covers: left, top, width and height.
         */
        private int @NotNull [] findFootprint() {
            int size = SIZES.get(this.kind);

            int left = (int) Math.round((double) this.x / CELL - size / 2.0);
            int top = (int) Math.round((double) this.y / CELL - size / 2.0);

            return new int[]{left, top, size, size};
        }
    }


    /**
     * Checks a map.
     *
     * @param map the edited map, of square cells
     * @return the results in the order symmetry, pockets, lanes, base sites
     */
    public static @NotNull List<@NotNull Result> check(@NotNull EditorMap map) {
        return new MapChecks(map).run();
    }

    /**
     * Tells which places of a map have free ground for a unit near them, as a unit a trigger creates searches the free position nearest to a
     * place: a walk cell within the reach whose clearance holds the unit's extent. Units placed on the map do not count, as they may move.
     *
     * @param map    the edited map, of square cells
     * @param places the places, each the world x, the world y and the extent of the unit in world units from its centre
     * @param reach  the distance in world units within which the free ground is searched
     * @return for each place {@code true} if the unit finds free ground, {@code false} otherwise
     */
    public static boolean @NotNull [] findRoom(@NotNull EditorMap map, @NotNull List<int @NotNull []> places, int reach) {
        MapChecks checks = new MapChecks(map);
        int[] clearance = checks.findClearance();
        int walkColumns = checks.columnCount * WALK;
        int walkRows = checks.rowCount * WALK;
        int walkSize = CELL / WALK;
        boolean[] room = new boolean[places.size()];

        for (int index = 0; index < places.size(); index++) {
            int[] place = places.get(index);
            int needed = Math.max(1, (place[2] + walkSize - 1) / walkSize);
            int firstColumn = Math.max(0, (place[0] - reach) / walkSize);
            int lastColumn = Math.min(walkColumns - 1, (place[0] + reach) / walkSize);
            int firstRow = Math.max(0, (place[1] - reach) / walkSize);
            int lastRow = Math.min(walkRows - 1, (place[1] + reach) / walkSize);

            for (int walkRow = firstRow; walkRow <= lastRow && !room[index]; walkRow++) {
                for (int walkColumn = firstColumn; walkColumn <= lastColumn && !room[index]; walkColumn++) {
                    double distanceX = (walkColumn + CENTER) * walkSize - place[0];
                    double distanceY = (walkRow + CENTER) * walkSize - place[1];

                    room[index] = distanceX * distanceX + distanceY * distanceY <= (double) reach * reach &&
                                  clearance[walkRow * walkColumns + walkColumn] >= needed;
                }
            }
        }

        return room;
    }


    private static void addDifference(@NotNull List<@NotNull EditorText> parts, @NotNull List<double @NotNull []> places, @NotNull EditorText part,
                                      double @Nullable [] place) {
        if (place != null) {
            parts.add(part);
            places.add(place);
        }
    }

    /**
     * Lists the images of the map as moves: for each a flag whether it mirrors left to right, whether top to bottom and whether it swaps the
     * columns and the rows, the map itself left out.
     */
    private static @NotNull List<int @NotNull []> findMoves(int players, boolean square) {
        List<int[]> moves = new ArrayList<>();

        moves.add(new int[]{1, 1, 0});

        if (players >= FOUR_PLAYERS) {
            moves.add(new int[]{1, 0, 0});
            moves.add(new int[]{0, 1, 0});
        }

        if (players >= EIGHT_PLAYERS && square) {
            moves.add(new int[]{0, 0, 1});
            moves.add(new int[]{1, 1, 1});
            moves.add(new int[]{1, 0, 1});
            moves.add(new int[]{0, 1, 1});
        }

        return moves;
    }

    private static boolean isNearHall(int middleX, int middleY, @NotNull List<double @NotNull []> halls) {
        for (double[] hall : halls) {
            double distanceX = (double) middleX / CELL - hall[0];
            double distanceY = (double) middleY / CELL - hall[1];

            if (distanceX * distanceX + distanceY * distanceY <= FIELD_REACH * FIELD_REACH) {
                return true;
            }
        }

        return false;
    }

    /**
     * Finds the smallest number of cells between the footprint of a hall centred at a place (in cells) and the footprint of a husk, along the
     * columns or the rows, whichever is larger.
     */
    private static int findHallGap(double x, double y, @NotNull List<double @NotNull []> husks) {
        double nearest = Double.MAX_VALUE;

        if (husks.isEmpty()) {
            return FAR_GAP;
        }

        for (double[] husk : husks) {
            nearest = Math.min(nearest, Math.max(Math.abs(x - husk[0]), Math.abs(y - husk[1])));
        }

        return (int) nearest - (HALL + SIZES.get(HUSK)) / 2;
    }

    /**
     * Groups the husks (in cells) into fields as the computer player does: the husks joined by steps within {@value #FIELD_REACH} cells.
     */
    private static @NotNull List<@NotNull List<double @NotNull []>> findFields(@NotNull List<double @NotNull []> husks) {
        List<List<double[]>> fields = new ArrayList<>();

        for (double[] place : husks) {
            List<double[]> merged = new ArrayList<>();

            for (int index = fields.size() - 1; index >= 0; index--) {
                if (isInReach(fields.get(index), place)) {
                    merged.addAll(0, fields.remove(index));
                }
            }

            merged.add(place);
            fields.add(merged);
        }

        return fields;
    }

    private static boolean isInReach(@NotNull List<double @NotNull []> field, double @NotNull [] place) {
        for (double[] husk : field) {
            double distanceX = place[0] - husk[0];
            double distanceY = place[1] - husk[1];

            if (distanceX * distanceX + distanceY * distanceY <= FIELD_REACH * FIELD_REACH) {
                return true;
            }
        }

        return false;
    }

    private final @NotNull EditorMap map;
    private final int columnCount;
    private final int rowCount;

    private final @NotNull List<@NotNull PlacedObject> objects;

    private MapChecks(@NotNull EditorMap map) {
        GridTopology grid = map.getTileGrid();

        this.map         = map;
        this.columnCount = grid.getColumnCount();
        this.rowCount    = grid.getRowCount();

        this.objects = new ArrayList<>();

        for (PreplacedUnit unit : map.getUnits()) {
            String name = unit.getType().getId().getName();

            if (SIZES.containsKey(name)) {
                this.objects.add(new PlacedObject(name, unit.getX(), unit.getY(), unit.getResourceAmount()));
            }
        }
    }

    private @NotNull List<@NotNull Result> run() {
        List<Result> results = new ArrayList<>();
        int[] clearance = this.findClearance();
        List<double[]> places = new ArrayList<>();

        for (StartLocation start : this.map.getStartLocations()) {
            places.add(new double[]{(double) start.getX() / CELL, (double) start.getY() / CELL});
        }

        for (PlacedObject object : this.objects) {
            if (object.kind.equals(STACK)) {
                places.add(new double[]{(double) object.x / CELL, (double) object.y / CELL});
            }
        }

        results.add(this.checkSymmetry());
        results.add(this.checkPockets(clearance));
        results.add(this.checkLanes(clearance, places));
        results.add(this.checkHalls());

        return results;
    }


    private @NotNull Result checkSymmetry() {
        int players = this.map.getStartLocations().size();
        boolean square = this.columnCount == this.rowCount;
        int[] use = new int[this.columnCount * this.rowCount];
        int[] basins = new int[use.length];
        CellLayer smog = this.map.findLayer(EditorMapCodec.SMOG_LAYER);

        for (int row = 0; row < this.rowCount; row++) {
            for (int column = 0; column < this.columnCount; column++) {
                char ground = this.map.getGround(column, row);

                use[row * this.columnCount + column]    = (ground != BlankMapUtils.SUNKEN_GROUND ? 1 : 0) + (BUILDABLE.indexOf(ground) >= 0 ? 1 : 0);
                basins[row * this.columnCount + column] = smog != null ? smog.get(column, row) : 0;
            }
        }

        List<int[]> moves = findMoves(players, square);
        List<EditorText> parts = new ArrayList<>();
        List<double[]> places = new ArrayList<>();

        addDifference(parts, places, EditorText.CHECK_PART_GROUND, this.findCellDifference(use, moves));
        addDifference(parts, places, EditorText.CHECK_PART_OBJECTS, this.findObjectDifference(moves));
        addDifference(parts, places, EditorText.CHECK_PART_STARTS, this.findStartDifference(moves));
        addDifference(parts, places, EditorText.CHECK_PART_SMOG, this.findCellDifference(basins, moves));

        if (parts.isEmpty()) {
            return new Result(EditorText.CHECK_SYMMETRY, true, EditorText.CHECK_PASSED, List.of());
        }

        return new Result(EditorText.CHECK_SYMMETRY, false, EditorText.CHECK_SYMMETRY_DIFFERS, parts).at(places.getFirst()[0], places.getFirst()[1]);
    }

    /**
     * Finds the world centre of a cell whose value differs from the value of its image, or {@code null} if every cell matches its images.
     */
    private double @Nullable [] findCellDifference(int @NotNull [] cells, @NotNull List<int @NotNull []> moves) {
        for (int[] move : moves) {
            for (int row = 0; row < this.rowCount; row++) {
                for (int column = 0; column < this.columnCount; column++) {
                    int movedColumn = move[0] == 1 ? this.columnCount - 1 - column : column;
                    int movedRow = move[1] == 1 ? this.rowCount - 1 - row : row;
                    int sourceColumn = move[2] == 1 ? movedRow : movedColumn;
                    int sourceRow = move[2] == 1 ? movedColumn : movedRow;

                    if (cells[row * this.columnCount + column] != cells[sourceRow * this.columnCount + sourceColumn]) {
                        return new double[]{(column + CENTER) * CELL, (row + CENTER) * CELL};
                    }
                }
            }
        }

        return null;
    }

    private int @NotNull [] movePlace(int @NotNull [] move, int x, int y) {
        int width = this.columnCount * CELL;
        int height = this.rowCount * CELL;
        int movedX = move[0] == 1 ? width - x : x;
        int movedY = move[1] == 1 ? height - y : y;

        return move[2] == 1 ? new int[]{movedY, movedX} : new int[]{movedX, movedY};
    }

    /**
     * Finds the place of a map object whose image holds no equal object, or {@code null} if every object has its images.
     */
    private double @Nullable [] findObjectDifference(@NotNull List<int @NotNull []> moves) {
        Set<String> placed = new HashSet<>();

        for (PlacedObject object : this.objects) {
            placed.add(object.kind + ' ' + object.x + ' ' + object.y + ' ' + object.amount);
        }

        for (int[] move : moves) {
            for (PlacedObject object : this.objects) {
                int[] place = this.movePlace(move, object.x, object.y);

                if (!placed.contains(object.kind + ' ' + place[0] + ' ' + place[1] + ' ' + object.amount)) {
                    return new double[]{object.x, object.y};
                }
            }
        }

        return null;
    }

    /**
     * Finds the place of a start whose image holds no start, or {@code null} if every start has its images.
     */
    private double @Nullable [] findStartDifference(@NotNull List<int @NotNull []> moves) {
        Set<String> placed = new HashSet<>();

        for (StartLocation start : this.map.getStartLocations()) {
            placed.add(start.getX() + " " + start.getY());
        }

        for (int[] move : moves) {
            for (StartLocation start : this.map.getStartLocations()) {
                int[] place = this.movePlace(move, start.getX(), start.getY());

                if (!placed.contains(place[0] + " " + place[1])) {
                    return new double[]{start.getX(), start.getY()};
                }
            }
        }

        return null;
    }


    /**
     * Finds the clearance of every walk cell, {@code 0} for a cell that is not free, at most {@value #LANE} times {@value #WALK}.
     */
    private int @NotNull [] findClearance() {
        int walkColumns = this.columnCount * WALK;
        int walkRows = this.rowCount * WALK;
        int limit = LANE * WALK;
        boolean[] free = new boolean[walkColumns * walkRows];

        for (int walkRow = 0; walkRow < walkRows; walkRow++) {
            for (int walkColumn = 0; walkColumn < walkColumns; walkColumn++) {
                free[walkRow * walkColumns + walkColumn] = this.map.getGround(walkColumn / WALK, walkRow / WALK) != BlankMapUtils.SUNKEN_GROUND;
            }
        }

        for (PlacedObject object : this.objects) {
            int[] cells = object.findFootprint();

            for (int walkRow = Math.max(0, cells[1] * WALK); walkRow < Math.min(walkRows, (cells[1] + cells[3]) * WALK); walkRow++) {
                for (int walkColumn = Math.max(0, cells[0] * WALK); walkColumn < Math.min(walkColumns, (cells[0] + cells[2]) * WALK); walkColumn++) {
                    free[walkRow * walkColumns + walkColumn] = false;
                }
            }
        }

        int[] clearance = new int[free.length];

        for (int walkRow = 0; walkRow < walkRows; walkRow++) {
            for (int walkColumn = 0; walkColumn < walkColumns; walkColumn++) {
                int cell = walkRow * walkColumns + walkColumn;
                int edge = Math.min(Math.min(walkColumn, walkRow), Math.min(walkColumns - 1 - walkColumn, walkRows - 1 - walkRow)) + 1;

                clearance[cell] = free[cell] ? Math.min(edge, limit) : 0;
            }
        }

        this.spreadClearance(clearance, walkColumns, walkRows, true);
        this.spreadClearance(clearance, walkColumns, walkRows, false);

        return clearance;
    }

    /**
     * Lowers each walk cell's clearance to one more than its neighbours' in one pass over the grid, forwards from the top left or backwards
     * from the bottom right; the two passes give the distance to the nearest cell that is not free.
     */
    private void spreadClearance(int @NotNull [] clearance, int walkColumns, int walkRows, boolean forwards) {
        int step = forwards ? 1 : -1;
        int firstRow = forwards ? 0 : walkRows - 1;
        int firstColumn = forwards ? 0 : walkColumns - 1;

        for (int walkRow = firstRow; walkRow >= 0 && walkRow < walkRows; walkRow += step) {
            for (int walkColumn = firstColumn; walkColumn >= 0 && walkColumn < walkColumns; walkColumn += step) {
                int cell = walkRow * walkColumns + walkColumn;

                if (clearance[cell] == 0) {
                    continue;
                }

                int lowest = clearance[cell];

                for (int[] neighbour : new int[][]{{-step, 0}, {-step, -step}, {0, -step}, {step, -step}}) {
                    int column = walkColumn + neighbour[0];
                    int row = walkRow + neighbour[1];

                    if (column >= 0 && column < walkColumns && row >= 0 && row < walkRows) {
                        lowest = Math.min(lowest, clearance[row * walkColumns + column] + 1);
                    }
                }

                clearance[cell] = lowest;
            }
        }
    }

    /**
     * Numbers the pieces of the walk cells of a clearance, joined by steps to the eight neighbours: {@code 0} for a cell below the clearance,
     * the largest piece {@code 1}. The piece sizes, the largest first, follow in the second array.
     */
    private int @NotNull [] @NotNull [] findPieces(int @NotNull [] clearance, int need) {
        int walkColumns = this.columnCount * WALK;
        int walkRows = this.rowCount * WALK;
        int[] pieces = new int[clearance.length];
        List<Integer> sizes = new ArrayList<>();
        ArrayDeque<Integer> open = new ArrayDeque<>();

        for (int start = 0; start < clearance.length; start++) {
            if (clearance[start] < need || pieces[start] != 0) {
                continue;
            }

            int number = sizes.size() + 1;
            int count = 0;

            pieces[start] = number;
            open.push(start);

            while (!open.isEmpty()) {
                int cell = open.pop();
                int cellColumn = cell % walkColumns;
                int cellRow = cell / walkColumns;

                count++;

                for (int row = cellRow - 1; row <= cellRow + 1; row++) {
                    for (int column = cellColumn - 1; column <= cellColumn + 1; column++) {
                        int next = row * walkColumns + column;

                        if (column >= 0 && column < walkColumns && row >= 0 && row < walkRows && clearance[next] >= need && pieces[next] == 0) {
                            pieces[next] = number;
                            open.push(next);
                        }
                    }
                }
            }

            sizes.add(count);
        }

        Integer[] order = new Integer[sizes.size()];
        int[] ranks = new int[sizes.size() + 1];
        int[] sorted = new int[sizes.size()];

        for (int index = 0; index < order.length; index++) {
            order[index] = index;
        }

        Arrays.sort(order, (first, second) -> Integer.compare(sizes.get(second), sizes.get(first)));

        for (int rank = 0; rank < order.length; rank++) {
            ranks[order[rank] + 1] = rank + 1;
            sorted[rank]           = sizes.get(order[rank]);
        }

        for (int cell = 0; cell < pieces.length; cell++) {
            pieces[cell] = ranks[pieces[cell]];
        }

        return new int[][]{pieces, sorted};
    }

    private @NotNull Result checkPockets(int @NotNull [] clearance) {
        int[][] found = this.findPieces(clearance, INFANTRY);
        int pieceCount = found[1].length;
        Result result = new Result(EditorText.CHECK_POCKETS, pieceCount == 1, EditorText.CHECK_POCKETS_VALUE, List.of(), pieceCount);
        int walkColumns = this.columnCount * WALK;

        for (int cell = 0; pieceCount > 1 && cell < found[0].length; cell++) {
            if (found[0][cell] == 2) {
                return result.at((cell % walkColumns + CENTER) * CELL / WALK, (cell / walkColumns + CENTER) * CELL / WALK);
            }
        }

        return result;
    }

    private @NotNull Result checkLanes(int @NotNull [] clearance, @NotNull List<double @NotNull []> places) {
        int[] crawlerPieces = this.findPieces(clearance, CRAWLER)[0];
        int[] lanePieces = this.findPieces(clearance, LANE * WALK / 2)[0];
        int crawler = this.countJoined(crawlerPieces, places);
        int lane = this.countJoined(lanePieces, places);
        boolean passed = crawler == places.size() && lane == places.size();
        Result result = new Result(EditorText.CHECK_LANES, passed, EditorText.CHECK_LANES_VALUE, List.of(),
                                   crawler, places.size(), lane, places.size());

        for (double[] place : places) {
            if (this.countJoined(crawlerPieces, List.of(place)) == 0 || this.countJoined(lanePieces, List.of(place)) == 0) {
                return result.at(place[0] * CELL, place[1] * CELL);
            }
        }

        return result;
    }

    /**
     * Counts the places with a walk cell of the largest piece within {@value #PIECE_REACH} cells.
     */
    private int countJoined(int @NotNull [] pieces, @NotNull List<double @NotNull []> places) {
        int walkColumns = this.columnCount * WALK;
        int walkRows = this.rowCount * WALK;
        double reach = PIECE_REACH * WALK;
        int joined = 0;

        for (double[] place : places) {
            double centerX = place[0] * WALK;
            double centerY = place[1] * WALK;
            int lowest = 0;
            int lastRow = Math.min(walkRows - 1, (int) (centerY + reach) + 1);
            int lastColumn = Math.min(walkColumns - 1, (int) (centerX + reach) + 1);

            for (int row = Math.max(0, (int) (centerY - reach) - 1); row <= lastRow; row++) {
                for (int column = Math.max(0, (int) (centerX - reach) - 1); column <= lastColumn; column++) {
                    double distanceX = column + CENTER - centerX;
                    double distanceY = row + CENTER - centerY;
                    int piece = pieces[row * walkColumns + column];

                    if (piece > 0 && distanceX * distanceX + distanceY * distanceY <= reach * reach && (lowest == 0 || piece < lowest)) {
                        lowest = piece;
                    }
                }
            }

            joined += lowest == 1 ? 1 : 0;
        }

        return joined;
    }


    private @NotNull Result checkHalls() {
        boolean[] taken = new boolean[this.columnCount * this.rowCount];
        boolean[] kept = new boolean[taken.length];
        List<double[]> husks = new ArrayList<>();
        List<double[]> halls = new ArrayList<>();

        for (PlacedObject object : this.objects) {
            int[] cells = object.findFootprint();

            this.mark(taken, cells[0], cells[1], cells[0] + cells[2], cells[1] + cells[3]);
            this.mark(kept, cells[0] - HALL_MARGIN, cells[1] - HALL_MARGIN, cells[0] + cells[2] + HALL_MARGIN, cells[1] + cells[3] + HALL_MARGIN);

            if (object.kind.equals(HUSK)) {
                husks.add(new double[]{(double) object.x / CELL, (double) object.y / CELL});
            }
        }

        for (StartLocation start : this.map.getStartLocations()) {
            halls.add(new double[]{(double) start.getX() / CELL, (double) start.getY() / CELL});
        }

        int fittingStarts = 0;
        double[] problem = null;

        for (double[] hall : halls) {
            boolean fitting = this.fits(hall[0], hall[1], taken) && findHallGap(hall[0], hall[1], husks) >= SPACING;

            fittingStarts += fitting ? 1 : 0;

            if (!fitting && problem == null) {
                problem = new double[]{hall[0] * CELL, hall[1] * CELL};
            }
        }

        List<List<double[]>> fields = findFields(husks);
        int searched = 0;
        int sited = 0;

        for (List<double[]> field : fields) {
            int middleX = 0;
            int middleY = 0;

            for (double[] husk : field) {
                middleX += (int) Math.round(husk[0] * CELL);
                middleY += (int) Math.round(husk[1] * CELL);
            }

            middleX = Math.floorDiv(middleX, field.size());
            middleY = Math.floorDiv(middleY, field.size());

            if (isNearHall(middleX, middleY, halls)) {
                continue;
            }

            boolean found = this.findSite(middleX, middleY, kept, husks);

            searched++;
            sited += found ? 1 : 0;

            if (!found && problem == null) {
                problem = new double[]{middleX, middleY};
            }
        }

        boolean passed = fittingStarts == halls.size() && sited == searched;
        Result result = new Result(EditorText.CHECK_HALLS, passed, EditorText.CHECK_HALLS_VALUE, List.of(),
                                   fittingStarts, halls.size(), sited, searched);

        return problem != null ? result.at(problem[0], problem[1]) : result;
    }

    private boolean findSite(int middleX, int middleY, boolean @NotNull [] kept, @NotNull List<double @NotNull []> husks) {
        int column = Math.floorDiv(middleX - HALL * CELL / 2, CELL);
        int row = Math.floorDiv(middleY - HALL * CELL / 2, CELL);

        for (int down = -HALL_SEARCH; down <= HALL_SEARCH; down++) {
            for (int right = -HALL_SEARCH; right <= HALL_SEARCH; right++) {
                double x = (double) ((column + right) * CELL + HALL * CELL / 2) / CELL;
                double y = (double) ((row + down) * CELL + HALL * CELL / 2) / CELL;

                if (this.fits(x, y, kept) && findHallGap(x, y, husks) >= SPACING) {
                    return true;
                }
            }
        }

        return false;
    }

    private void mark(boolean @NotNull [] cells, int left, int top, int right, int bottom) {
        for (int row = Math.max(0, top); row < Math.min(this.rowCount, bottom); row++) {
            for (int column = Math.max(0, left); column < Math.min(this.columnCount, right); column++) {
                cells[row * this.columnCount + column] = true;
            }
        }
    }

    /**
     * Checks whether a town hall centred at a place (in cells) lies on the map on building ground and on no cell of the room.
     */
    private boolean fits(double x, double y, boolean @NotNull [] room) {
        int left = (int) (x - HALL / 2.0);
        int top = (int) (y - HALL / 2.0);

        if (left < 0 || top < 0 || left > this.columnCount - HALL || top > this.rowCount - HALL) {
            return false;
        }

        for (int row = top; row < top + HALL; row++) {
            for (int column = left; column < left + HALL; column++) {
                if (room[row * this.columnCount + column] || BUILDABLE.indexOf(this.map.getGround(column, row)) < 0) {
                    return false;
                }
            }
        }

        return true;
    }
}
