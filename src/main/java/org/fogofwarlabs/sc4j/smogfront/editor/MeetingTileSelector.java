package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.engine.resource.graphics.TilesetLegend;
import org.fogofwarlabs.sc4j.engine.terrain.StandardBoundaryTileSelector;
import org.fogofwarlabs.sc4j.engine.terrain.TerrainLayer;
import org.jetbrains.annotations.NotNull;

/**
 * Selects tiles as the {@link StandardBoundaryTileSelector} does, over a tileset that also has a tile for every way three or more grounds meet at
 * the corners of a cell: a cell whose corners have one or two grounds takes the engine's boundary tile, a cell whose corners have three or more
 * its meeting tile.
 * <p>
 * The meeting tiles follow the tiles of the grounds in the tileset, the first of them numbered as the count of the grounds' tiles. They are
 * one per way the grounds lie on the corners in the topology's clockwise order, in counting order of the corners' ground positions with the
 * first corner the most significant digit, among only the ways with three or more grounds.
 */
public final class MeetingTileSelector extends StandardBoundaryTileSelector {
    private static final int NO_MEETING = -1;
    private static final int MEETING_GROUNDS = 3;

    /**
     * Counts the different grounds of one way the grounds lie on the corners.
     */
    private static int countGrounds(int way, int groundCount, int cornerCount) {
        long seen = 0;
        int rest = way;

        for (int corner = 0; corner < cornerCount; corner++) {
            seen |= 1L << rest % groundCount;
            rest /= groundCount;
        }

        return Long.bitCount(seen);
    }

    private final int groundCount;
    private final int @NotNull [] meetingTiles;

    /**
     * Creates a {@link MeetingTileSelector} instance.
     *
     * @param legend      the grounds in ground order, the lowest first, and their tiles
     * @param cornerCount the number of corners of a cell of the map's topology ({@link GridTopology#getCornerCount})
     */
    public MeetingTileSelector(@NotNull TilesetLegend legend, int cornerCount) {
        super(legend);

        String codes = legend.getCodes();
        int firstTile = 0;

        for (int index = 0; index < codes.length(); index++) {
            firstTile += legend.getVariantCount(codes.charAt(index));
        }

        this.groundCount  = codes.length();
        this.meetingTiles = new int[(int) Math.pow(codes.length(), cornerCount)];

        int meeting = 0;

        for (int way = 0; way < this.meetingTiles.length; way++) {
            boolean meets = countGrounds(way, this.groundCount, cornerCount) >= MEETING_GROUNDS;

            this.meetingTiles[way] = meets ? firstTile + meeting : NO_MEETING;

            if (meets) {
                meeting++;
            }
        }
    }


    /**
     * Selects the tile of a cell: its meeting tile where three or more grounds meet at its corners, else the engine's tile of the highest
     * ground of its corners over the highest ground of its other corners.
     *
     * @param grounds the grounds of the corners, a layer over the corner grid of the map
     * @param column  the column of the cell
     * @param row     the row of the cell
     * @return the tile of the cell, {@code 0} or more
     * @throws IndexOutOfBoundsException if the cell is outside the map, the corner grid without its last column and row
     * @throws IllegalArgumentException  if a ground of the cell's corners is not in the legend or its tile count is not a multiple of its variant size
     */
    @Override
    public int selectTile(@NotNull TerrainLayer grounds, int column, int row) {
        GridTopology cornerGrid = grounds.getGrid();
        int way = 0;

        if (column >= 0 && column < cornerGrid.getColumnCount() - 1 && row >= 0 && row < cornerGrid.getRowCount() - 1) {
            for (int corner = 0; corner < cornerGrid.getCornerCount(); corner++) {
                way = way * this.groundCount + this.findCornerGround(grounds, column, row, corner);
            }

            if (this.meetingTiles[way] != NO_MEETING) {
                return this.meetingTiles[way];
            }
        }

        return super.selectTile(grounds, column, row);
    }
}
