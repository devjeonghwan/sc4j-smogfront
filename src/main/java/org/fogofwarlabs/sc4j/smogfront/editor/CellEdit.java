package org.fogofwarlabs.sc4j.smogfront.editor;

import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents a change of cells of an edited map, such as a stroke of a brush: for each changed cell its ground code, its final tile and its
 * values in the map's cell layers before and after the change.
 * <p>
 * A {@link Builder} changes the map and records each change; a cell changed twice keeps the value it had before the first change.
 */
public final class CellEdit implements MapEdit {
    private static final int BEFORE = 0;
    private static final int AFTER = 1;

    /**
     * Builds {@link CellEdit} instances. A builder changes the cells of a map and records the changes.
     */
    public static final class Builder {
        private static void record(@NotNull Map<@NotNull Integer, int @NotNull []> changes, int cell, int before, int after) {
            int[] change = changes.get(cell);

            if (change == null) {
                changes.put(cell, new int[]{before, after});
            } else {
                change[AFTER] = after;
            }
        }

        private final @NotNull EditorMap map;

        private final @NotNull Map<@NotNull Integer, int @NotNull []> grounds;
        private final @NotNull Map<@NotNull Integer, int @NotNull []> tiles;
        private final @NotNull Map<@NotNull String, @NotNull Map<@NotNull Integer, int @NotNull []>> layers;

        /**
         * Creates a {@link Builder} instance that changes a map.
         *
         * @param map the edited map
         */
        public Builder(@NotNull EditorMap map) {
            this.map = map;

            this.grounds = new LinkedHashMap<>();
            this.tiles   = new LinkedHashMap<>();
            this.layers  = new LinkedHashMap<>();
        }

        /**
         * @return the edited map
         */
        public @NotNull EditorMap getMap() {
            return this.map;
        }

        /**
         * @return {@code true} if no cell changed, {@code false} otherwise
         */
        public boolean isEmpty() {
            return this.grounds.isEmpty() && this.tiles.isEmpty() && this.layers.isEmpty();
        }


        /**
         * Sets the ground code of a cell; its tile stays.
         *
         * @param column the column
         * @param row    the row
         * @param ground the ground code, a code of the map's legend
         */
        public void setGround(int column, int row, char ground) {
            char before = this.map.getGround(column, row);

            if (before != ground) {
                this.map.setGround(column, row, ground);
                record(this.grounds, row * this.map.getTileGrid().getColumnCount() + column, before, ground);
            }
        }

        /**
         * Sets the final tile of a cell.
         *
         * @param column the column
         * @param row    the row
         * @param tile   the number of the cell's picture in the tileset
         */
        public void setTile(int column, int row, int tile) {
            int before = this.map.getTile(column, row);

            if (before != tile) {
                this.map.setTile(column, row, tile);
                record(this.tiles, row * this.map.getTileGrid().getColumnCount() + column, before, tile);
            }
        }

        /**
         * Sets the value of a cell in a layer of the map.
         *
         * @param layer  the layer, of the edited map
         * @param column the column
         * @param row    the row
         * @param value  the value, {@code 0} up to the layer's maximum
         */
        public void setValue(@NotNull CellLayer layer, int column, int row, int value) {
            int before = layer.get(column, row);

            if (before != value) {
                layer.set(column, row, value);
                record(this.layers.computeIfAbsent(layer.getName(), name -> new LinkedHashMap<>()),
                       row * layer.getColumnCount() + column, before, value);
            }
        }

        /**
         * Builds a {@link CellEdit} instance of the recorded changes.
         *
         * @return the built {@link CellEdit} instance
         */
        public @NotNull CellEdit build() {
            return new CellEdit(this);
        }
    }

    private final @NotNull Map<@NotNull Integer, int @NotNull []> grounds;
    private final @NotNull Map<@NotNull Integer, int @NotNull []> tiles;
    private final @NotNull Map<@NotNull String, @NotNull Map<@NotNull Integer, int @NotNull []>> layers;

    private CellEdit(@NotNull Builder builder) {
        this.grounds = Map.copyOf(builder.grounds);
        this.tiles   = Map.copyOf(builder.tiles);
        this.layers  = Map.copyOf(builder.layers);
    }

    /**
     * Takes the change back: every changed cell gets its values from before the change.
     *
     * @param map the edited map, in its state after the change
     */
    @Override
    public void undo(@NotNull EditorMap map) {
        this.apply(map, BEFORE);
    }

    /**
     * Makes the change again: every changed cell gets its values from after the change.
     *
     * @param map the edited map, in its state before the change
     */
    @Override
    public void redo(@NotNull EditorMap map) {
        this.apply(map, AFTER);
    }

    private void apply(@NotNull EditorMap map, int side) {
        int columnCount = map.getTileGrid().getColumnCount();

        for (Map.Entry<Integer, int[]> change : this.grounds.entrySet()) {
            map.setGround(change.getKey() % columnCount, change.getKey() / columnCount, (char) change.getValue()[side]);
        }

        for (Map.Entry<Integer, int[]> change : this.tiles.entrySet()) {
            map.setTile(change.getKey() % columnCount, change.getKey() / columnCount, change.getValue()[side]);
        }

        for (Map.Entry<String, Map<Integer, int[]>> layerChanges : this.layers.entrySet()) {
            CellLayer layer = map.findLayer(layerChanges.getKey());

            if (layer == null) {
                continue;
            }

            for (Map.Entry<Integer, int[]> change : layerChanges.getValue().entrySet()) {
                layer.set(change.getKey() % columnCount, change.getKey() / columnCount, change.getValue()[side]);
            }
        }
    }
}
