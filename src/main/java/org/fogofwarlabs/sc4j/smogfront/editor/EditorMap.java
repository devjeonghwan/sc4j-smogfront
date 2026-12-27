package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.map.PreplacedUnit;
import org.fogofwarlabs.sc4j.engine.map.RectangleRegion;
import org.fogofwarlabs.sc4j.engine.map.StartLocation;
import org.fogofwarlabs.sc4j.engine.map.format.json.StandardMapData;
import org.fogofwarlabs.sc4j.engine.map.format.json.StandardMapTile;
import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.smogfront.editor.trigger.TriggerEdits;
import org.fogofwarlabs.sc4j.smogfront.map.MapDecal;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.CustomMapData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Holds a map while it is edited: what a map of the engine JSON map format holds ({@link StandardMapData}), as values that change, so that the
 * editor changes the map in place and {@link EditorMapCodec} builds the engine map model from it.
 * <p>
 * The terrain is the ground code of every cell, a code of the map's legend, and its final tile, the picture the game draws; a mod's map
 * sections that cover every cell may keep their values in named {@link CellLayer}s. The start locations, preplaced units, decals and locations
 * are kept in map order, each an object that does not change, replaced by the edits. The triggers are kept in the form of the map file, one
 * JSON object each ({@link TriggerEdits}), and the declarations of a custom map as its {@link CustomMapData}.
 */
public final class EditorMap {
    private @NotNull String name;

    private final @NotNull String tilesetName;
    private final @NotNull GridTopology tileGrid;
    private final int walkDivisions;
    private final @NotNull Map<@NotNull Character, @NotNull StandardMapTile> legend;

    private final char @NotNull [] grounds;
    private final int @NotNull [] tiles;
    private final @NotNull Map<@NotNull String, @NotNull CellLayer> layers;

    private int neutralSlot;

    private final @NotNull List<@NotNull StartLocation> startLocations;
    private final @NotNull List<@NotNull PreplacedUnit> units;
    private final @NotNull List<@NotNull MapDecal> decals;
    private final @NotNull List<@NotNull RectangleRegion> locations;

    private final @NotNull List<@NotNull Map<@NotNull String, @Nullable Object>> triggers;
    private @Nullable CustomMapData customMap;

    /**
     * Creates an {@link EditorMap} instance of one ground and its first tile, without start locations, units, decals, locations and triggers, as a
     * map for melee games.
     *
     * @param name          the map name
     * @param tilesetName   the name of the tileset graphics
     * @param tileGrid      the topology of the map's cells
     * @param walkDivisions the walk cells along each side of a cell
     * @param legend        the terrain of each ground code in legend order, copied
     * @param ground        the ground code of every cell, a code of the legend
     * @param neutralSlot   the map's neutral slot, which owns the resources
     * @throws IllegalArgumentException if the ground is not in the legend
     */
    public EditorMap(@NotNull String name, @NotNull String tilesetName, @NotNull GridTopology tileGrid, int walkDivisions,
                     @NotNull Map<@NotNull Character, @NotNull StandardMapTile> legend, char ground, int neutralSlot) {
        if (!legend.containsKey(ground)) {
            throw Exceptions.newIllegalArgumentException("The ground {0} is not in the legend {1}.", ground, legend.keySet());
        }

        this.name = name;

        this.tilesetName   = tilesetName;
        this.tileGrid      = tileGrid;
        this.walkDivisions = walkDivisions;
        this.legend        = Collections.unmodifiableMap(new LinkedHashMap<>(legend));

        this.grounds = new char[tileGrid.getColumnCount() * tileGrid.getRowCount()];
        this.tiles   = new int[this.grounds.length];
        this.layers  = new LinkedHashMap<>();

        this.neutralSlot = neutralSlot;

        this.startLocations = new ArrayList<>();
        this.units          = new ArrayList<>();
        this.decals         = new ArrayList<>();
        this.locations      = new ArrayList<>();

        this.triggers  = new ArrayList<>();
        this.customMap = null;

        Arrays.fill(this.grounds, ground);
    }

    /**
     * @return the map name
     */
    public @NotNull String getName() {
        return this.name;
    }

    /**
     * Sets the map name.
     *
     * @param name the map name
     */
    public void setName(@NotNull String name) {
        this.name = name;
    }

    /**
     * @return the name of the tileset graphics
     */
    public @NotNull String getTilesetName() {
        return this.tilesetName;
    }

    /**
     * @return the topology of the map's cells
     */
    public @NotNull GridTopology getTileGrid() {
        return this.tileGrid;
    }

    /**
     * @return the walk cells along each side of a cell
     */
    public int getWalkDivisions() {
        return this.walkDivisions;
    }

    /**
     * @return the terrain of each ground code in legend order, unmodifiable
     */
    public @NotNull Map<@NotNull Character, @NotNull StandardMapTile> getLegend() {
        return this.legend;
    }

    /**
     * @return the map's neutral slot, which owns the resources
     */
    public int getNeutralSlot() {
        return this.neutralSlot;
    }

    /**
     * Sets the map's neutral slot.
     *
     * @param neutralSlot the neutral slot, at least {@code 0}
     */
    public void setNeutralSlot(int neutralSlot) {
        this.neutralSlot = neutralSlot;
    }

    /**
     * @return the start locations in map order, unmodifiable
     */
    public @NotNull List<@NotNull StartLocation> getStartLocations() {
        return Collections.unmodifiableList(this.startLocations);
    }

    /**
     * Replaces the start locations.
     *
     * @param startLocations the start locations in map order, copied
     */
    public void setStartLocations(@NotNull List<@NotNull StartLocation> startLocations) {
        List<StartLocation> copied = List.copyOf(startLocations);

        this.startLocations.clear();
        this.startLocations.addAll(copied);
    }

    /**
     * @return the preplaced units in map order, the resource containers among them, unmodifiable
     */
    public @NotNull List<@NotNull PreplacedUnit> getUnits() {
        return Collections.unmodifiableList(this.units);
    }

    /**
     * Replaces the preplaced units.
     *
     * @param units the preplaced units in map order, copied
     */
    public void setUnits(@NotNull List<@NotNull PreplacedUnit> units) {
        List<PreplacedUnit> copied = List.copyOf(units);

        this.units.clear();
        this.units.addAll(copied);
    }

    /**
     * @return the decals in drawing order, unmodifiable
     */
    public @NotNull List<@NotNull MapDecal> getDecals() {
        return Collections.unmodifiableList(this.decals);
    }

    /**
     * Replaces the decals.
     *
     * @param decals the decals in drawing order, copied
     */
    public void setDecals(@NotNull List<@NotNull MapDecal> decals) {
        List<MapDecal> copied = List.copyOf(decals);

        this.decals.clear();
        this.decals.addAll(copied);
    }

    /**
     * @return the named locations in map order, unmodifiable
     */
    public @NotNull List<@NotNull RectangleRegion> getLocations() {
        return Collections.unmodifiableList(this.locations);
    }

    /**
     * Replaces the named locations.
     *
     * @param locations the named locations in map order, copied
     */
    public void setLocations(@NotNull List<@NotNull RectangleRegion> locations) {
        List<RectangleRegion> copied = List.copyOf(locations);

        this.locations.clear();
        this.locations.addAll(copied);
    }

    /**
     * @return the triggers in map order, each the JSON object of the map file, unmodifiable
     */
    public @NotNull List<@NotNull Map<@NotNull String, @Nullable Object>> getTriggers() {
        return Collections.unmodifiableList(this.triggers);
    }

    /**
     * Replaces the triggers.
     *
     * @param triggers the triggers in map order, each the JSON object of the map file, copied; the objects are not changed afterwards
     */
    public void setTriggers(@NotNull List<@NotNull Map<@NotNull String, @Nullable Object>> triggers) {
        List<Map<String, Object>> copied = new ArrayList<>(triggers);

        this.triggers.clear();
        this.triggers.addAll(copied);
    }

    /**
     * @return the declarations of a custom map, or {@code null} for a map for melee games
     */
    public @Nullable CustomMapData getCustomMap() {
        return this.customMap;
    }

    /**
     * Sets the declarations of a custom map.
     *
     * @param customMap the declarations, or {@code null} for a map for melee games
     */
    public void setCustomMap(@Nullable CustomMapData customMap) {
        this.customMap = customMap;
    }


    /**
     * Returns the ground code of a cell.
     *
     * @param column the column
     * @param row    the row
     * @return the ground code, a code of the legend
     */
    public char getGround(int column, int row) {
        return this.grounds[row * this.tileGrid.getColumnCount() + column];
    }

    /**
     * Sets the ground code of a cell; its tile stays.
     *
     * @param column the column
     * @param row    the row
     * @param ground the ground code
     * @throws IllegalArgumentException if the ground is not in the legend
     */
    public void setGround(int column, int row, char ground) {
        if (!this.legend.containsKey(ground)) {
            throw Exceptions.newIllegalArgumentException("The ground {0} is not in the legend {1}.", ground, this.legend.keySet());
        }

        this.grounds[row * this.tileGrid.getColumnCount() + column] = ground;
    }

    /**
     * Returns the final tile of a cell.
     *
     * @param column the column
     * @param row    the row
     * @return the number of the cell's picture in the tileset
     */
    public int getTile(int column, int row) {
        return this.tiles[row * this.tileGrid.getColumnCount() + column];
    }

    /**
     * Sets the final tile of a cell.
     *
     * @param column the column
     * @param row    the row
     * @param tile   the number of the cell's picture in the tileset, {@code 0} or more
     */
    public void setTile(int column, int row, int tile) {
        this.tiles[row * this.tileGrid.getColumnCount() + column] = tile;
    }

    /**
     * Finds a layer of cell values.
     *
     * @param name the name of the layer
     * @return the layer, or {@code null} if the map has none of the name
     */
    public @Nullable CellLayer findLayer(@NotNull String name) {
        return this.layers.get(name);
    }

    /**
     * Returns a layer of cell values, added with {@code 0} in every cell if the map has none of the name.
     *
     * @param name         the name of the layer
     * @param maximumValue the largest value of a cell of an added layer
     * @return the layer
     */
    public @NotNull CellLayer requireLayer(@NotNull String name, int maximumValue) {
        return this.layers.computeIfAbsent(name, key -> new CellLayer(key, maximumValue,
                                                                      this.tileGrid.getColumnCount(), this.tileGrid.getRowCount()));
    }
}
