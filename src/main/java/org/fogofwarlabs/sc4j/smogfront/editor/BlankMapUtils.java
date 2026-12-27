package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.content.registry.ContentSchema;
import org.fogofwarlabs.sc4j.engine.content.type.ContentId;
import org.fogofwarlabs.sc4j.engine.content.type.MovementLayer;
import org.fogofwarlabs.sc4j.engine.map.format.json.StandardMapTile;
import org.fogofwarlabs.sc4j.engine.map.grid.SquareGridTopology;
import org.fogofwarlabs.sc4j.engine.trigger.StandardTriggerUtils;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Creates the new maps of the editor: a square map of the game's grounds and cell size, all of the lowest ground, whose players win by
 * destroying every other player's structures ({@link StandardTriggerUtils#createAnnihilation}).
 * <p>
 * Every ground can be crossed on foot except {@value #SUNKEN_GROUND}; every ground can be built on except {@value #ROUGH_GROUND} and
 * {@value #SUNKEN_GROUND}.
 */
public final class BlankMapUtils {
    /**
     * The tilesets of the game, each with a tile for every ground.
     */
    public static final @NotNull List<@NotNull String> TILESETS = List.of("smogland", "mire", "frost");

    /**
     * The map sizes in cells along each side, the smallest first.
     */
    public static final @NotNull List<@NotNull Integer> SIZES = List.of(64, 96, 128, 160, 192);
    /**
     * The most players a map holds.
     */
    public static final int MAXIMUM_PLAYERS = 8;

    /**
     * The ground codes in the order of the legend of the game's map files.
     */
    public static final @NotNull String GROUNDS = ".prmh~";
    /**
     * The ground that cannot be crossed on foot, such as sludge.
     */
    public static final char SUNKEN_GROUND = '~';
    /**
     * The ground that can be crossed on foot but not built on.
     */
    public static final char ROUGH_GROUND = 'h';

    private static final int CELL_SIZE = 32;
    private static final int WALK_DIVISIONS = 4;
    private static final int ELEVATION = 0;

    private static final @NotNull ContentId GROUND_LAYER = ContentId.of(ContentId.ENGINE_NAMESPACE, "ground");

    /**
     * Creates an {@link EditorMap} instance of a new map for melee games, which a player wins by destroying the structures of the others.
     *
     * @param codec       the codec of the maps, with the content schema with the ground movement layer
     * @param name        the map name
     * @param tilesetName the tileset, one of {@link #TILESETS}
     * @param size        the cells along each side, at least {@code 1}
     * @param playerCount the players, {@code 1} up to {@value #MAXIMUM_PLAYERS}; the neutral slot follows their slots
     * @return the created {@link EditorMap} instance, without tiles until they are laid ({@link GroundTiling})
     * @throws IllegalArgumentException if the schema has no ground layer or a count is out of range
     * @throws IOException              if the format cannot write the triggers of the map
     */
    public static @NotNull EditorMap create(@NotNull EditorMapCodec codec, @NotNull String name, @NotNull String tilesetName,
                                            int size, int playerCount) throws IOException {
        if (size < 1 || playerCount < 1 || playerCount > MAXIMUM_PLAYERS) {
            throw Exceptions.newIllegalArgumentException("A new map has at least one cell and 1 to {0} players, not {1} and {2}.",
                                                         MAXIMUM_PLAYERS, size, playerCount);
        }

        EditorMap map = new EditorMap(name, tilesetName,
                                      new SquareGridTopology(CELL_SIZE, size, size), WALK_DIVISIONS,
                                      createLegend(codec.getSchema()), GROUNDS.charAt(0), playerCount);

        map.setTriggers(codec.writeTriggers(map, StandardTriggerUtils.createAnnihilation()));

        return map;
    }

    /**
     * Creates the legend of the game's grounds.
     *
     * @param schema the content schema with the ground movement layer
     * @return the terrain of each ground code in legend order
     * @throws IllegalArgumentException if the schema has no ground layer
     */
    public static @NotNull Map<@NotNull Character, @NotNull StandardMapTile> createLegend(@NotNull ContentSchema schema) {
        MovementLayer ground = schema.getTypes(MovementLayer.KIND).find(GROUND_LAYER);
        Map<Character, StandardMapTile> legend = new LinkedHashMap<>();

        if (ground == null) {
            throw Exceptions.newIllegalArgumentException("The content has no movement layer {0}.", GROUND_LAYER);
        }

        for (char code : GROUNDS.toCharArray()) {
            List<MovementLayer> passable = code == SUNKEN_GROUND ? List.of() : List.of(ground);

            legend.put(code, new StandardMapTile(passable, code != SUNKEN_GROUND && code != ROUGH_GROUND, ELEVATION));
        }

        return legend;
    }

    private BlankMapUtils() {
    }
}
