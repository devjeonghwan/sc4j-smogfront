package org.fogofwarlabs.sc4j.smogfront.client;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.client.world.layer.TerrainColors;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.engine.resource.ResourceProvider;
import org.fogofwarlabs.sc4j.engine.resource.ResourceTypes;
import org.fogofwarlabs.sc4j.engine.resource.graphics.TileGraphics;
import org.fogofwarlabs.sc4j.engine.resource.graphics.TilesetLegend;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * Holds the average colour of each ground of a tileset, for the minimap and the plans of the maps.
 */
public final class GroundColors {
    /**
     * The tile codes of the grounds of the maps, lowest first; a code that is none of them counts as the lowest ground.
     */
    private static final @NotNull String GROUNDS = ".prhm~";

    /**
     * The colour of the ground on the minimap without the colours of a tileset, packed {@code 0xAARRGGBB}.
     */
    private static final int MINIMAP_GROUND_COLOR = 0xFF645A52;
    /**
     * The colour on the minimap of the ground units cannot cross without the colours of a tileset, packed {@code 0xAARRGGBB}.
     */
    private static final int MINIMAP_SLUDGE_COLOR = 0xFF1A1810;

    private static final int OPAQUE = 0xFF000000;
    private static final int CHANNEL_MASK = 0xFF;
    private static final int RED_SHIFT = 16;
    private static final int GREEN_SHIFT = 8;

    /**
     * Reads the colours of the grounds of a tileset: the average colour of the first tile of each ground.
     *
     * @param resources the resources with the tileset
     * @param tileset   the name of the tileset
     * @return the created {@link GroundColors} instance
     * @throws IOException if the tileset cannot be read or lacks a ground
     */
    public static @NotNull GroundColors read(@NotNull ResourceProvider resources, @NotNull String tileset) throws IOException {
        ResourceKey key = ResourceKey.of(tileset);
        TileGraphics graphics = resources.load(ResourceTypes.TILE_GRAPHICS, key);
        TilesetLegend legend = resources.load(ResourceTypes.TILESET_LEGEND, key);
        int[] tile = new int[graphics.getTileWidth() * graphics.getTileHeight()];
        int[] colors = new int[GROUNDS.length()];

        for (int ground = 0; ground < colors.length; ground++) {
            char code = GROUNDS.charAt(ground);

            if (!legend.hasCode(code)) {
                throw Exceptions.newIOException("The tileset {0} lacks the ground {1}.", tileset, code);
            }

            int top = graphics.getTileY(legend.getTile(code, 0));

            graphics.getPixels().copyValues(0, top, graphics.getTileWidth(), graphics.getTileHeight(), tile, 0);

            colors[ground] = average(tile);
        }

        return new GroundColors(colors);
    }

    /**
     * Creates a {@link TerrainColors} instance for the minimap: the colour of the lowest ground for the ground, and the colour of the highest
     * for the ground units cannot cross.
     *
     * @param colors the colours of the map's tileset, or {@code null} for the colours of the game
     * @return the created {@link TerrainColors} instance
     */
    public static @NotNull TerrainColors createMinimapColors(@Nullable GroundColors colors) {
        if (colors == null) {
            return new TerrainColors(new int[]{MINIMAP_GROUND_COLOR}, MINIMAP_SLUDGE_COLOR);
        }

        return new TerrainColors(new int[]{colors.colors[0]}, colors.colors[GROUNDS.length() - 1]);
    }

    private static int average(int @NotNull [] colors) {
        long red = 0;
        long green = 0;
        long blue = 0;

        for (int color : colors) {
            red += color >>> RED_SHIFT & CHANNEL_MASK;
            green += color >>> GREEN_SHIFT & CHANNEL_MASK;
            blue += color & CHANNEL_MASK;
        }

        int count = Math.max(colors.length, 1);

        return OPAQUE | (int) (red / count) << RED_SHIFT | (int) (green / count) << GREEN_SHIFT | (int) (blue / count);
    }


    private final int @NotNull [] colors;

    private GroundColors(int @NotNull [] colors) {
        this.colors = colors;
    }

    /**
     * Returns the colour of a ground.
     *
     * @param code the tile code of a map cell
     * @return the colour, packed {@code 0xAARRGGBB}
     */
    public int getColor(int code) {
        return this.colors[Math.max(GROUNDS.indexOf((char) code), 0)];
    }
}
