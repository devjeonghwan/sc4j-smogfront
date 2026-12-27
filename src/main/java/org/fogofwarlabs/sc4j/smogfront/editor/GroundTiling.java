package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.engine.map.grid.IsometricGridTopology;
import org.fogofwarlabs.sc4j.engine.map.grid.SquareGridTopology;
import org.fogofwarlabs.sc4j.engine.resource.graphics.TilesetLegend;
import org.fogofwarlabs.sc4j.engine.terrain.BoundaryTileSelector;
import org.fogofwarlabs.sc4j.engine.terrain.TerrainLayer;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;

/**
 * Picks the final tiles of an edited map from the ground codes of its cells: gives each corner of the cells a ground from the cells around it,
 * then each cell the tile its tile selector picks for the grounds of its corners ({@link BoundaryTileSelector}, by default a
 * {@link MeetingTileSelector} over the tileset's legend).
 * <p>
 * The ground of a corner is the most frequent ground of the cells that meet there, the highest of equals, where a cell past the map's edge
 * counts as the cell at the edge. The sunken ground, the ground units cannot enter, counts only where all the cells that meet at the corner have
 * it, so that it never shows on a cell a unit can enter. A cell of the sunken ground without such a corner gets the sunken ground on those of
 * its corners with the most sunken cells around, so that every cell a unit cannot enter shows some.
 * <p>
 * A change of the ground of a cell changes the grounds of the corners within two cells of it and so the tiles within two cells of it
 * ({@link #layTiles(CellEdit.Builder, int, int, int, int)}); the tiles of the other cells, such as tiles chosen by hand, stay.
 */
public final class GroundTiling {
    private static final int CORNER_REACH = 2;
    private static final int TILE_REACH = 2;

    /**
     * Creates the corner grid of a map's topology: the grid of the same topology with one more column and row.
     *
     * @param tileGrid the topology of the map's cells
     * @return the created corner grid
     * @throws IllegalArgumentException if the topology is neither square nor diamond cells
     */
    public static @NotNull GridTopology createCornerGrid(@NotNull GridTopology tileGrid) {
        return switch (tileGrid) {
            case SquareGridTopology square -> new SquareGridTopology(square.getCellSize(), square.getColumnCount() + 1, square.getRowCount() + 1);
            case IsometricGridTopology diamonds -> new IsometricGridTopology(diamonds.getCellWidth(), diamonds.getCellHeight(),
                                                                             diamonds.getColumnCount() + 1, diamonds.getRowCount() + 1);
            default -> throw Exceptions.newIllegalArgumentException("The grid {0} has no corner grid.", tileGrid.getClass().getName());
        };
    }

    private final @NotNull String groundOrder;
    private final char sunkenGround;
    private final @NotNull BoundaryTileSelector selector;

    private final @NotNull TerrainLayer corners;
    private final int @NotNull [] cellGrounds;
    private final int @NotNull [] cornerCounts;

    /**
     * Creates a {@link GroundTiling} instance over a tileset's legend with a {@link MeetingTileSelector}.
     *
     * @param legend       the grounds in ground order, the lowest first, and their tiles
     * @param sunkenGround the ground units cannot enter, a code of the legend
     * @param tileGrid     the topology of the map's cells
     * @throws IllegalArgumentException if the sunken ground is not in the legend or the topology has no corner grid
     */
    public GroundTiling(@NotNull TilesetLegend legend, char sunkenGround, @NotNull GridTopology tileGrid) {
        this(legend.getCodes(), sunkenGround, new MeetingTileSelector(legend, tileGrid.getCornerCount()), tileGrid);
    }

    /**
     * Creates a {@link GroundTiling} instance.
     *
     * @param groundOrder  the ground codes in ground order, the lowest first, as the selector reads them
     * @param sunkenGround the ground units cannot enter, one of the codes
     * @param selector     the selector of the tile of a cell from the grounds of its corners
     * @param tileGrid     the topology of the map's cells
     * @throws IllegalArgumentException if the sunken ground is not one of the codes or the topology has no corner grid
     */
    public GroundTiling(@NotNull String groundOrder, char sunkenGround, @NotNull BoundaryTileSelector selector, @NotNull GridTopology tileGrid) {
        if (groundOrder.indexOf(sunkenGround) < 0) {
            throw Exceptions.newIllegalArgumentException("The sunken ground {0} is not one of the grounds {1}.", sunkenGround, groundOrder);
        }

        this.groundOrder  = groundOrder;
        this.sunkenGround = sunkenGround;
        this.selector     = selector;

        this.corners      = new TerrainLayer(createCornerGrid(tileGrid));
        this.cellGrounds  = new int[tileGrid.getCornerCount()];
        this.cornerCounts = new int[groundOrder.length()];
    }


    /**
     * Picks the tile of every cell of a map from the grounds of its cells and sets it.
     *
     * @param map the edited map
     * @throws IllegalArgumentException if a cell has a ground that is not one of the codes
     */
    public void layTiles(@NotNull EditorMap map) {
        GridTopology tileGrid = map.getTileGrid();

        this.findCorners(map, 0, 0, tileGrid.getColumnCount(), tileGrid.getRowCount());

        for (int row = 0; row < tileGrid.getRowCount(); row++) {
            for (int column = 0; column < tileGrid.getColumnCount(); column++) {
                map.setTile(column, row, this.selector.selectTile(this.corners, column, row));
            }
        }
    }

    /**
     * Picks the tiles of the cells whose corners a change of the grounds of a rectangle of cells changes and sets them through an edit.
     *
     * @param edit   the edit of the map, which records the changed tiles
     * @param left   the first column of the changed cells
     * @param top    the first row of the changed cells
     * @param right  the last column of the changed cells, inclusive
     * @param bottom the last row of the changed cells, inclusive
     * @throws IllegalArgumentException if a cell has a ground that is not one of the codes
     */
    public void layTiles(CellEdit.@NotNull Builder edit, int left, int top, int right, int bottom) {
        EditorMap map = edit.getMap();
        GridTopology tileGrid = map.getTileGrid();
        int firstCornerColumn = Math.max(0, left - CORNER_REACH);
        int firstCornerRow = Math.max(0, top - CORNER_REACH);
        int lastCornerColumn = Math.min(tileGrid.getColumnCount(), right + 1 + CORNER_REACH);
        int lastCornerRow = Math.min(tileGrid.getRowCount(), bottom + 1 + CORNER_REACH);

        this.findCorners(map, firstCornerColumn, firstCornerRow, lastCornerColumn, lastCornerRow);

        for (int row = Math.max(0, top - TILE_REACH); row <= Math.min(tileGrid.getRowCount() - 1, bottom + TILE_REACH); row++) {
            for (int column = Math.max(0, left - TILE_REACH); column <= Math.min(tileGrid.getColumnCount() - 1, right + TILE_REACH); column++) {
                edit.setTile(column, row, this.selector.selectTile(this.corners, column, row));
            }
        }
    }

    /**
     * Gives the corners of a rectangle of the corner grid their grounds, and the corners around them the grounds they need to pick the tiles of
     * the cells whose corners lie in the rectangle.
     */
    private void findCorners(@NotNull EditorMap map, int firstColumn, int firstRow, int lastColumn, int lastRow) {
        GridTopology cornerGrid = this.corners.getGrid();
        int fromColumn = Math.max(0, firstColumn - 1);
        int fromRow = Math.max(0, firstRow - 1);
        int toColumn = Math.min(cornerGrid.getColumnCount() - 1, lastColumn + 1);
        int toRow = Math.min(cornerGrid.getRowCount() - 1, lastRow + 1);

        for (int row = fromRow; row <= toRow; row++) {
            for (int column = fromColumn; column <= toColumn; column++) {
                this.corners.set(column, row, this.findCornerGround(map, column, row));
            }
        }
    }

    /**
     * Finds the ground of a corner: the most frequent ground of the cells that meet there, or the sunken ground where all of them have it or
     * a sunken cell there needs it.
     */
    private char findCornerGround(@NotNull EditorMap map, int column, int row) {
        int sunken = this.groundOrder.indexOf(this.sunkenGround);
        int wet = this.readCellGrounds(map, column, row);

        if (wet == this.cellGrounds.length || this.needsSunkenGround(map, column, row, wet)) {
            return this.sunkenGround;
        }

        Arrays.fill(this.cornerCounts, 0);

        for (int ground : this.cellGrounds) {
            if (ground != sunken) {
                this.cornerCounts[ground]++;
            }
        }

        int found = 0;

        for (int ground = 1; ground < this.cornerCounts.length; ground++) {
            if (this.cornerCounts[ground] >= this.cornerCounts[found]) {
                found = ground;
            }
        }

        return this.groundOrder.charAt(found);
    }

    /**
     * Reads the grounds of the cells that meet at a corner, clockwise from the top left, the cells past the map's edge counted as the cell at
     * the edge, and counts those of the sunken ground.
     */
    private int readCellGrounds(@NotNull EditorMap map, int column, int row) {
        GridTopology tileGrid = map.getTileGrid();
        int left = Math.clamp(column - 1, 0, tileGrid.getColumnCount() - 1);
        int right = Math.clamp(column, 0, tileGrid.getColumnCount() - 1);
        int top = Math.clamp(row - 1, 0, tileGrid.getRowCount() - 1);
        int bottom = Math.clamp(row, 0, tileGrid.getRowCount() - 1);

        this.cellGrounds[0] = this.findGround(map.getGround(left, top));
        this.cellGrounds[1] = this.findGround(map.getGround(right, top));
        this.cellGrounds[2] = this.findGround(map.getGround(right, bottom));
        this.cellGrounds[3] = this.findGround(map.getGround(left, bottom));

        return this.countSunkenCells(map, column, row);
    }

    /**
     * Counts the cells of the sunken ground that meet at a corner, the cells past the map's edge counted as the cell at the edge.
     */
    private int countSunkenCells(@NotNull EditorMap map, int column, int row) {
        GridTopology tileGrid = map.getTileGrid();
        int left = Math.clamp(column - 1, 0, tileGrid.getColumnCount() - 1);
        int right = Math.clamp(column, 0, tileGrid.getColumnCount() - 1);
        int top = Math.clamp(row - 1, 0, tileGrid.getRowCount() - 1);
        int bottom = Math.clamp(row, 0, tileGrid.getRowCount() - 1);
        int count = 0;

        count += map.getGround(left, top) == this.sunkenGround ? 1 : 0;
        count += map.getGround(right, top) == this.sunkenGround ? 1 : 0;
        count += map.getGround(right, bottom) == this.sunkenGround ? 1 : 0;
        count += map.getGround(left, bottom) == this.sunkenGround ? 1 : 0;

        return count;
    }

    /**
     * Checks whether a corner takes the sunken ground for a sunken cell it belongs to that has no corner all of whose cells are sunken: the
     * corner is one of that cell's corners with the most sunken cells around.
     */
    private boolean needsSunkenGround(@NotNull EditorMap map, int column, int row, int wet) {
        GridTopology tileGrid = map.getTileGrid();

        for (int cellRow = row - 1; cellRow <= row; cellRow++) {
            for (int cellColumn = column - 1; cellColumn <= column; cellColumn++) {
                if (!tileGrid.contains(cellColumn, cellRow) || map.getGround(cellColumn, cellRow) != this.sunkenGround) {
                    continue;
                }

                int most = 0;

                for (int cornerRow = cellRow; cornerRow <= cellRow + 1; cornerRow++) {
                    for (int cornerColumn = cellColumn; cornerColumn <= cellColumn + 1; cornerColumn++) {
                        most = Math.max(most, this.countSunkenCells(map, cornerColumn, cornerRow));
                    }
                }

                if (most < this.cellGrounds.length && wet == most) {
                    return true;
                }
            }
        }

        return false;
    }

    private int findGround(char code) {
        int ground = this.groundOrder.indexOf(code);

        if (ground < 0) {
            throw Exceptions.newIllegalArgumentException("The ground {0} is not one of the grounds {1}.", code, this.groundOrder);
        }

        return ground;
    }
}
