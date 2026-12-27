package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.base.exception.IgnoreException;
import org.fogofwarlabs.sc4j.engine.client.camera.Camera;
import org.fogofwarlabs.sc4j.engine.client.camera.ViewTransform;
import org.fogofwarlabs.sc4j.engine.client.projection.SquareProjection;
import org.fogofwarlabs.sc4j.engine.client.projection.WorldProjection;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.render.CanvasState;
import org.fogofwarlabs.sc4j.engine.client.render.Texture;
import org.fogofwarlabs.sc4j.engine.client.render.TextureSampling;
import org.fogofwarlabs.sc4j.engine.client.render.residency.ResidencyPolicies;
import org.fogofwarlabs.sc4j.engine.client.render.residency.ResidencyPool;
import org.fogofwarlabs.sc4j.engine.client.render.residency.ResidentResource;
import org.fogofwarlabs.sc4j.engine.client.render.sprite.SpriteDraw;
import org.fogofwarlabs.sc4j.engine.client.render.upload.TileArrayPreparation;
import org.fogofwarlabs.sc4j.engine.client.render.upload.TileTextures;
import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.world.sprite.SpriteDrawer;
import org.fogofwarlabs.sc4j.engine.client.world.sprite.VisualSprite;
import org.fogofwarlabs.sc4j.engine.content.type.MovementLayer;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.map.PreplacedUnit;
import org.fogofwarlabs.sc4j.engine.map.RectangleRegion;
import org.fogofwarlabs.sc4j.engine.map.StartLocation;
import org.fogofwarlabs.sc4j.engine.map.format.json.StandardMapTile;
import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.engine.resource.ResourceTypes;
import org.fogofwarlabs.sc4j.engine.resource.graphics.TileGraphics;
import org.fogofwarlabs.sc4j.smogfront.client.DecalLayer;
import org.fogofwarlabs.sc4j.smogfront.client.GameSprites;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.menu.SetupScene;
import org.fogofwarlabs.sc4j.smogfront.client.ui.PaletteUtils;
import org.fogofwarlabs.sc4j.smogfront.map.MapDecal;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.*;

/**
 * Draws an edited map in the editor: the ground from its final tiles, the decals, the smog basins as haze over their cells, the preplaced units
 * in their owners' colours at their standing frame, the start locations as the frame of a town hall with the player's number, the locations as
 * named frames, and over them the editor's marks ({@link Marks}). A camera of the map ({@link #getCamera}) moves and zooms the view.
 */
public final class EditorView implements AutoCloseable {
    private static final @NotNull String GROUND_POOL = "smogfront editor ground";

    private static final int OPAQUE_WHITE = 0xFFFFFFFF;
    private static final int COLOR_ALPHA_MASK = 0xFFFFFF00;
    private static final int OPAQUE_ALPHA = 0xFF;
    private static final float HALF = 0.5f;

    private static final int OUTSIDE_COLOR = 0x0E0C0AFF;
    private static final int UNWALKABLE_COLOR = 0xD0403070;
    private static final int NEUTRAL_TEAM_COLOR = SpriteDraw.NO_TEAM_COLOR;
    private static final int GHOST_TINT = 0xFFFFFFA0;
    private static final int BLOCKED_GHOST_TINT = 0xFF6050A0;
    private static final int DECAL_GHOST_COLOR = 0xFFFFFFA0;
    private static final int BRUSH_COLOR = 0xFFD08AFF;
    private static final int PAINT_FILL_ALPHA = 0x60;
    private static final float FRAME_THICKNESS = 2;

    private static final int SMOG_COLOR = 0x00B4A078;
    private static final int SMOG_ALPHA_PER_LEVEL = 18;
    private static final int SMOG_SHIFT = 24;
    private static final int SMOG_FAINT = 0xFFFFFFA8;

    private static final int GRID_COLOR = 0x00000048;
    private static final int GRID_MAJOR_COLOR = 0x00000090;
    private static final float GRID_SPACING = 12;
    private static final int GRID_LARGEST_STEP = 16;
    private static final int GRID_MAJOR = 4;

    private static final int HALL_CELLS = 5;
    private static final int MARKER_FILL_ALPHA = 0x30;
    private static final float START_ZOOM = 0.5f;

    private static final int LOCATION_COLOR = 0x9CC8E0C0;
    private static final int CHOSEN_LOCATION_COLOR = 0xE0F4FFFF;
    private static final int LOCATION_FILL_ALPHA = 0x18;
    private static final float LABEL_INSET = 4;
    private static final float LABEL_BACKING = 2;
    private static final int LABEL_BACKING_COLOR = 0x101418B0;

    private static final int PICTURE_CENTER = 1024;

    // The edges of a rectangle in the outline of its corners on the screen.
    static final int OUTLINE_LEFT = 0;
    static final int OUTLINE_TOP = 1;
    static final int OUTLINE_RIGHT = 4;
    static final int OUTLINE_BOTTOM = 5;

    /**
     * Holds the editor's marks over the map: the cells under the brush, the ghost of what a click places, and where it lies, the location being drawn
     * and the chosen location.
     */
    public static final class Marks {
        private final @NotNull List<int @NotNull []> cells;
        private final @NotNull List<@NotNull PreplacedUnit> ghosts;
        private final @NotNull List<@NotNull Boolean> blockedGhosts;
        private final @NotNull List<int @NotNull []> starts;
        private final @NotNull List<@NotNull MapDecal> decals;

        private int brushLeft;
        private int brushTop;
        private int brushSize;

        private @Nullable RectangleRegion area;
        private @Nullable String chosenLocation;

        /**
         * Creates a {@link Marks} instance without marks.
         */
        public Marks() {
            this.cells         = new ArrayList<>();
            this.ghosts        = new ArrayList<>();
            this.blockedGhosts = new ArrayList<>();
            this.starts        = new ArrayList<>();
            this.decals        = new ArrayList<>();

            this.chosenLocation = null;

            this.clear();
        }

        /**
         * Removes every mark.
         */
        public void clear() {
            this.cells.clear();
            this.ghosts.clear();
            this.blockedGhosts.clear();
            this.starts.clear();
            this.decals.clear();

            this.brushLeft = 0;
            this.brushTop  = 0;
            this.brushSize = 0;

            this.area = null;
        }

        /**
         * Marks a rectangle of cells a tool paints; the marks of several rectangles add up.
         *
         * @param left   the first column
         * @param top    the first row
         * @param right  the last column
         * @param bottom the last row
         */
        public void addCells(int left, int top, int right, int bottom) {
            this.cells.add(new int[]{left, top, right, bottom});
        }

        /**
         * Marks the ghost of a unit a click places; the ghosts of several units add up.
         *
         * @param ghost the unit, or {@code null} for none
         */
        public void setGhost(@Nullable PreplacedUnit ghost) {
            if (ghost != null) {
                this.ghosts.add(ghost);
                this.blockedGhosts.add(false);
            }
        }

        /**
         * Marks the last marked ghost of a unit as one that does not fit where it stands, which shows it in red.
         *
         * @param ghostBlocked {@code true} if the unit does not fit
         */
        public void setGhostBlocked(boolean ghostBlocked) {
            if (!this.blockedGhosts.isEmpty()) {
                this.blockedGhosts.set(this.blockedGhosts.size() - 1, ghostBlocked);
            }
        }

        /**
         * Marks the place of a start location a click sets; the marks of several starts add up.
         *
         * @param slot the slot of the start
         * @param x    the world x
         * @param y    the world y
         */
        public void setStart(int slot, int x, int y) {
            this.starts.add(new int[]{slot, x, y});
        }

        /**
         * Marks the decal a click places; the marks of several decals add up.
         *
         * @param decal the decal, or {@code null} for none
         */
        public void setDecal(@Nullable MapDecal decal) {
            if (decal != null) {
                this.decals.add(decal);
            }
        }

        /**
         * Marks the rectangle of a location being drawn.
         *
         * @param area the rectangle in world units, or {@code null} for none
         */
        public void setArea(@Nullable RectangleRegion area) {
            this.area = area;
        }
    }

    /**
     * Draws a frame whose sides cover whole framebuffer pixels, so that all four sides look equally thick.
     */
    private static void drawFrame(@NotNull Canvas canvas, float left, float top, float width, float height, int color) {
        float sideX = Math.max(1, Math.round(FRAME_THICKNESS * canvas.getPixelScaleX())) / canvas.getPixelScaleX();
        float sideY = Math.max(1, Math.round(FRAME_THICKNESS * canvas.getPixelScaleY())) / canvas.getPixelScaleY();

        canvas.fillRectangle(left, top, width, sideY, color);
        canvas.fillRectangle(left, top + height - sideY, width, sideY, color);
        canvas.fillRectangle(left, top, sideX, height, color);
        canvas.fillRectangle(left + width - sideX, top, sideX, height, color);
    }

    private final @NotNull SmogfrontClient shared;
    private final @NotNull EditorMap map;
    private final @NotNull Camera camera;

    private final @NotNull ResidencyPool pool;
    private final @NotNull ResidentResource<TileTextures> tiles;
    private final int tileCount;
    private final @NotNull DecalLayer decals;

    private final @NotNull SpriteDrawer drawer;
    private final @NotNull SpriteDraw draw;
    private final @NotNull ViewTransform pictureView;
    private final float @NotNull [] corners;

    private final @NotNull Set<@NotNull ViewLayer> shownLayers;
    private boolean strongSmog;

    private @Nullable Texture smogTexture;
    private int @Nullable [] smogLevels;

    /**
     * Creates an {@link EditorView} instance of a map and uploads the pictures of its tileset; called on the render thread.
     *
     * @param shared the shared services of the game's scenes
     * @param map    the edited map
     * @throws IOException if the tileset cannot be read or uploaded
     */
    public EditorView(@NotNull SmogfrontClient shared, @NotNull EditorMap map) throws IOException {
        GridTopology grid = map.getTileGrid();
        Canvas canvas = shared.getClient().getCanvas();
        TileGraphics graphics = shared.getContent().getPack().load(ResourceTypes.TILE_GRAPHICS, ResourceKey.of(map.getTilesetName()));

        this.shared = shared;
        this.map    = map;
        this.camera = new Camera(new SquareProjection(), grid.getWorldWidth(), grid.getWorldHeight());

        this.pool      = shared.getResidency().createPool(GROUND_POOL, ResidencyPolicies.residentAtOpen());
        this.tiles     = this.pool.track(() -> new TileArrayPreparation(graphics, TextureSampling.LINEAR));
        this.tileCount = graphics.getTileCount();
        this.decals    = new DecalLayer(canvas, shared.getContent().getPack(), null);

        this.drawer      = new SpriteDrawer(canvas);
        this.draw        = new SpriteDraw();
        this.pictureView = new ViewTransform(new SquareProjection());
        this.corners     = new float[WorldProjection.OUTLINE_LENGTH];

        try {
            this.pool.awaitResident();
        } catch (IOException | RuntimeException exception) {
            this.close();

            throw exception;
        }

        this.camera.setZoomLimits(Camera.DEFAULT_MINIMUM_ZOOM / 2, Camera.DEFAULT_MAXIMUM_ZOOM);

        this.shownLayers = EnumSet.complementOf(EnumSet.of(ViewLayer.WALKABLE));
        this.strongSmog  = false;

        this.smogTexture = null;
        this.smogLevels  = null;
    }

    /**
     * @return the camera of the view
     */
    public @NotNull Camera getCamera() {
        return this.camera;
    }

    /**
     * @return the decal pictures of the view
     */
    public @NotNull DecalLayer getDecals() {
        return this.decals;
    }

    /**
     * Sets whether the view shows the lines between the cells.
     *
     * @param grid {@code true} to show them
     */
    public void setGrid(boolean grid) {
        this.setShown(ViewLayer.GRID, grid);
    }

    /**
     * Sets whether the view shows a part of the map.
     *
     * @param layer the part
     * @param shown {@code true} to show it
     */
    public void setShown(@NotNull ViewLayer layer, boolean shown) {
        if (shown) {
            this.shownLayers.add(layer);
        } else {
            this.shownLayers.remove(layer);
        }
    }

    /**
     * Sets whether the smog is drawn stronger, such as while it is painted.
     *
     * @param strongSmog {@code true} to draw it stronger
     */
    public void setStrongSmog(boolean strongSmog) {
        this.strongSmog = strongSmog;
    }


    /**
     * Draws a tile of the map's tileset into a square, for pictures of grounds.
     *
     * @param canvas the canvas
     * @param tile   the index of the tile
     * @param x      the left edge
     * @param y      the top edge
     * @param size   the size of the square
     */
    public void drawTile(@NotNull Canvas canvas, int tile, float x, float y, float size) {
        TileTextures textures = this.tiles.acquire();

        if (textures != null && tile >= 0 && tile < this.tileCount) {
            canvas.drawTextureLayer(textures.getTileArray(tile), textures.getTileLayer(tile), x, y, size, size, OPAQUE_WHITE);
        }
    }

    /**
     * Draws the standing frame of a unit type fitted into a square, for pictures of types without an icon.
     *
     * @param canvas    the canvas
     * @param type      the type
     * @param extent    the world size the square shows
     * @param teamColor the team colour, packed {@code 0xRRGGBBAA}
     * @param x         the left edge
     * @param y         the top edge
     * @param size      the size of the square
     * @return {@code true} if the type has a sprite that was drawn, {@code false} otherwise
     */
    public boolean drawUnitPicture(@NotNull Canvas canvas, @NotNull UnitType type, float extent, int teamColor, float x, float y, float size) {
        VisualSprite sprite = this.shared.getSprites().findUnitSprite(type);
        int pixels = Math.max(1, Math.round(size));
        float zoom = pixels / Math.max(1, extent);

        if (sprite == null) {
            return false;
        }

        this.pictureView.set(pixels, pixels, PICTURE_CENTER - pixels / zoom * HALF, PICTURE_CENTER - pixels / zoom * HALF, zoom);
        this.draw.setTeamColor(teamColor);
        this.draw.setTint(OPAQUE_WHITE);

        try (CanvasState ignored = canvas.save()) {
            canvas.translate(Math.round(x), Math.round(y));

            boolean drawn = this.drawer.draw(sprite.getSheets(), sprite.selectStandingFrame(), GameSprites.MATERIAL,
                                             PICTURE_CENTER, PICTURE_CENTER, this.pictureView, this.draw);

            this.drawer.flushStages();

            return drawn;
        }
    }

    /**
     * Draws the map and the marks in a rectangle of the surface.
     *
     * @param canvas the surface
     * @param width  the width of the map's area from the left edge
     * @param height the height of the map's area from the top edge
     * @param marks  the editor's marks
     * @param font   the font of the start numbers
     */
    public void draw(@NotNull Canvas canvas, int width, int height, @NotNull Marks marks, @NotNull Font font) {
        ViewTransform viewport = this.camera.getTransform();
        GridTopology grid = this.map.getTileGrid();

        this.camera.setScreenSize(width, height);
        canvas.fillRectangle(0, 0, width, height, OUTSIDE_COLOR);
        canvas.setClip(0, 0, width, height);

        int firstColumn = Math.clamp((int) Math.floor(viewport.screenToWorldX(0, 0) / grid.getCellWidth()), 0, grid.getColumnCount() - 1);
        int firstRow = Math.clamp((int) Math.floor(viewport.screenToWorldY(0, 0) / grid.getCellHeight()), 0, grid.getRowCount() - 1);
        int lastColumn = Math.clamp((int) Math.floor(viewport.screenToWorldX(width, height) / grid.getCellWidth()), 0, grid.getColumnCount() - 1);
        int lastRow = Math.clamp((int) Math.floor(viewport.screenToWorldY(width, height) / grid.getCellHeight()), 0, grid.getRowCount() - 1);

        this.drawGround(canvas, viewport, firstColumn, firstRow, lastColumn, lastRow);

        if (this.shownLayers.contains(ViewLayer.WALKABLE)) {
            this.drawUnwalkable(canvas, viewport, firstColumn, firstRow, lastColumn, lastRow);
        }

        if (this.shownLayers.contains(ViewLayer.DECALS)) {
            this.decals.draw(viewport, this.map.getDecals(), OPAQUE_WHITE);
        }

        if (this.shownLayers.contains(ViewLayer.SMOG) || this.strongSmog) {
            this.drawSmog(canvas, viewport);
        }

        if (this.shownLayers.contains(ViewLayer.GRID)) {
            this.drawGrid(canvas, viewport, firstColumn, firstRow, lastColumn, lastRow);
        }

        this.drawUnits(canvas, viewport, marks);
        this.drawStarts(canvas, viewport, font, marks);

        if (this.shownLayers.contains(ViewLayer.LOCATIONS)) {
            this.drawLocations(canvas, viewport, font, marks);
        }

        this.drawMarks(canvas, viewport, marks);

        canvas.setClip(0, 0, -1, -1);
    }

    private void drawGround(@NotNull Canvas canvas, @NotNull ViewTransform viewport, int firstColumn, int firstRow, int lastColumn, int lastRow) {
        TileTextures textures = this.tiles.acquire();
        GridTopology grid = this.map.getTileGrid();

        if (textures == null) {
            return;
        }

        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                int tile = this.map.getTile(column, row);

                if (tile < 0 || tile >= this.tileCount) {
                    continue;
                }

                this.outlineCell(viewport, grid, column, row);
                canvas.drawTextureLayer(textures.getTileArray(tile), textures.getTileLayer(tile),
                                        this.corners[OUTLINE_LEFT], this.corners[OUTLINE_TOP],
                                        this.corners[OUTLINE_RIGHT] - this.corners[OUTLINE_LEFT],
                                        this.corners[OUTLINE_BOTTOM] - this.corners[OUTLINE_TOP], OPAQUE_WHITE);
            }
        }
    }

    /**
     * Draws the smog basins as a soft haze: a picture of one pixel per cell, stretched over the map so that the levels blend from cell to
     * cell, painted again when a level changes.
     */
    private void drawSmog(@NotNull Canvas canvas, @NotNull ViewTransform viewport) {
        CellLayer smog = this.map.findLayer(EditorMapCodec.SMOG_LAYER);
        GridTopology grid = this.map.getTileGrid();

        if (smog == null || !smog.hasValues()) {
            return;
        }

        int columns = grid.getColumnCount();
        int rows = grid.getRowCount();
        int[] levels = new int[columns * rows];

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                levels[row * columns + column] = smog.get(column, row);
            }
        }

        if (this.smogTexture == null || !Arrays.equals(levels, this.smogLevels)) {
            int[] colors = new int[levels.length];

            for (int index = 0; index < levels.length; index++) {
                colors[index] = SMOG_COLOR | Math.min(OPAQUE_ALPHA, levels[index] * SMOG_ALPHA_PER_LEVEL) << SMOG_SHIFT;
            }

            this.closeSmog();

            this.smogTexture = canvas.uploadTexture(columns, rows, colors, TextureSampling.LINEAR);
            this.smogLevels  = levels;
        }

        viewport.outlineOnScreen(0, 0, grid.getWorldWidth(), grid.getWorldHeight(), this.corners);
        canvas.drawTexture(this.smogTexture, this.corners[OUTLINE_LEFT], this.corners[OUTLINE_TOP],
                           this.corners[OUTLINE_RIGHT] - this.corners[OUTLINE_LEFT], this.corners[OUTLINE_BOTTOM] - this.corners[OUTLINE_TOP],
                           this.strongSmog ? OPAQUE_WHITE : SMOG_FAINT);
    }

    private void closeSmog() {
        Texture current = this.smogTexture;

        this.smogTexture = null;

        if (current != null) {
            current.close();
        }
    }

    /**
     * Marks the cells whose ground units cannot walk on.
     */
    private void drawUnwalkable(@NotNull Canvas canvas, @NotNull ViewTransform viewport,
                                int firstColumn, int firstRow, int lastColumn, int lastRow) {
        GridTopology grid = this.map.getTileGrid();

        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                StandardMapTile tile = this.map.getLegend().get(this.map.getGround(column, row));

                if (tile == null || !tile.getPassableLayers().contains(MovementLayer.GROUND)) {
                    this.outlineCell(viewport, grid, column, row);
                    canvas.fillRectangle(this.corners[OUTLINE_LEFT], this.corners[OUTLINE_TOP],
                                         this.corners[OUTLINE_RIGHT] - this.corners[OUTLINE_LEFT],
                                         this.corners[OUTLINE_BOTTOM] - this.corners[OUTLINE_TOP], UNWALKABLE_COLOR);
                }
            }
        }
    }

    /**
     * Draws the cell lines, every cell's when the cells are large enough on screen and otherwise every second, fourth, ... cell's, with each
     * fourth line darker.
     */
    private void drawGrid(@NotNull Canvas canvas, @NotNull ViewTransform viewport, int firstColumn, int firstRow, int lastColumn, int lastRow) {
        GridTopology grid = this.map.getTileGrid();
        int step = 1;

        while (step < GRID_LARGEST_STEP && step * grid.getCellWidth() * viewport.getZoom() < GRID_SPACING) {
            step *= 2;
        }

        float top = viewport.worldToScreenY(0, firstRow * grid.getCellHeight());
        float bottom = viewport.worldToScreenY(0, (lastRow + 1) * grid.getCellHeight());
        float left = viewport.worldToScreenX(firstColumn * grid.getCellWidth(), 0);
        float right = viewport.worldToScreenX((lastColumn + 1) * grid.getCellWidth(), 0);
        float lineX = 1 / canvas.getPixelScaleX();
        float lineY = 1 / canvas.getPixelScaleY();

        for (int column = firstColumn / step * step; column <= lastColumn + 1; column += step) {
            float x = viewport.worldToScreenX(column * grid.getCellWidth(), 0);

            canvas.fillRectangle(x, top, lineX, bottom - top, column % (step * GRID_MAJOR) == 0 ? GRID_MAJOR_COLOR : GRID_COLOR);
        }

        for (int row = firstRow / step * step; row <= lastRow + 1; row += step) {
            float y = viewport.worldToScreenY(0, row * grid.getCellHeight());

            canvas.fillRectangle(left, y, right - left, lineY, row % (step * GRID_MAJOR) == 0 ? GRID_MAJOR_COLOR : GRID_COLOR);
        }
    }

    private void drawUnits(@NotNull Canvas canvas, @NotNull ViewTransform viewport, @NotNull Marks marks) {
        List<PreplacedUnit> units = new ArrayList<>(this.map.getUnits());
        GameSprites sprites = this.shared.getSprites();

        units.sort(Comparator.comparingInt(PreplacedUnit::getY));

        if (this.shownLayers.contains(ViewLayer.UNITS)) {
            for (PreplacedUnit unit : units) {
                this.drawUnit(canvas, viewport, sprites, unit, OPAQUE_WHITE);
            }
        }

        for (int index = 0; index < marks.ghosts.size(); index++) {
            this.drawUnit(canvas, viewport, sprites, marks.ghosts.get(index), marks.blockedGhosts.get(index) ? BLOCKED_GHOST_TINT : GHOST_TINT);
        }

        this.drawer.flushStages();
    }

    private void drawUnit(@NotNull Canvas canvas, @NotNull ViewTransform viewport, @NotNull GameSprites sprites,
                          @NotNull PreplacedUnit unit, int tint) {
        VisualSprite sprite = sprites.findUnitSprite(unit.getType());
        int owner = unit.getOwnerSlotIndex();
        int teamColor = owner == this.map.getNeutralSlot() ? NEUTRAL_TEAM_COLOR : SetupScene.getColor(owner) & COLOR_ALPHA_MASK | OPAQUE_ALPHA;

        this.draw.setTeamColor(teamColor);
        this.draw.setTint(tint);

        if (sprite == null || !this.drawer.draw(sprite.getSheets(), sprite.selectStandingFrame(), GameSprites.MATERIAL,
                                                unit.getX(), unit.getY(), viewport, this.draw)) {
            float size = this.map.getTileGrid().getCellWidth() * viewport.getZoom();
            float x = viewport.worldToScreenX(unit.getX(), unit.getY());
            float y = viewport.worldToScreenY(unit.getX(), unit.getY());

            canvas.fillRectangle(x - size * HALF, y - size * HALF, size, size, teamColor);
        }
    }

    private void drawStarts(@NotNull Canvas canvas, @NotNull ViewTransform viewport, @NotNull Font font, @NotNull Marks marks) {
        for (StartLocation start : this.map.getStartLocations()) {
            this.drawStart(canvas, viewport, font, start.getSlotIndex(), start.getX(), start.getY(), OPAQUE_ALPHA);
        }

        for (int[] start : marks.starts) {
            this.drawStart(canvas, viewport, font, start[0], start[1], start[2], OPAQUE_ALPHA / 2);
        }
    }

    private void drawStart(@NotNull Canvas canvas, @NotNull ViewTransform viewport, @NotNull Font font, int slot, int x, int y, int alpha) {
        float half = HALL_CELLS * this.map.getTileGrid().getCellWidth() * HALF;
        int color = SetupScene.getColor(slot) & COLOR_ALPHA_MASK;
        String number = String.valueOf(slot + 1);

        viewport.outlineOnScreen(x - half, y - half, x + half, y + half, this.corners);

        float left = this.corners[OUTLINE_LEFT];
        float top = this.corners[OUTLINE_TOP];
        float width = this.corners[OUTLINE_RIGHT] - left;
        float height = this.corners[OUTLINE_BOTTOM] - top;

        canvas.fillRectangle(left, top, width, height, color | MARKER_FILL_ALPHA * alpha / OPAQUE_ALPHA);
        drawFrame(canvas, left, top, width, height, color | alpha);

        if (viewport.getZoom() >= START_ZOOM || alpha == OPAQUE_ALPHA) {
            font.draw(canvas, number,
                      left + (width - font.measure(number)) * HALF, top + (height - font.getLineHeight()) * HALF,
                      PaletteUtils.TEXT & COLOR_ALPHA_MASK | alpha);
        }
    }

    private void drawLocations(@NotNull Canvas canvas, @NotNull ViewTransform viewport, @NotNull Font font, @NotNull Marks marks) {
        for (RectangleRegion location : this.map.getLocations()) {
            boolean chosen = location.getName().equals(marks.chosenLocation);

            this.drawArea(canvas, viewport, location, chosen ? CHOSEN_LOCATION_COLOR : LOCATION_COLOR);

            float labelLeft = this.corners[OUTLINE_LEFT] + LABEL_INSET;
            float labelTop = this.corners[OUTLINE_TOP] + LABEL_INSET;

            canvas.fillRectangle(labelLeft - LABEL_BACKING, labelTop - LABEL_BACKING,
                                 font.measure(location.getName()) + 2 * LABEL_BACKING, font.getLineHeight() + 2 * LABEL_BACKING, LABEL_BACKING_COLOR);
            font.draw(canvas, location.getName(), labelLeft, labelTop, chosen ? CHOSEN_LOCATION_COLOR : LOCATION_COLOR);
        }
    }

    private void drawArea(@NotNull Canvas canvas, @NotNull ViewTransform viewport, @NotNull RectangleRegion area, int color) {
        viewport.outlineOnScreen(area.getLeft(), area.getTop(), area.getRight(), area.getBottom(), this.corners);

        float width = this.corners[OUTLINE_RIGHT] - this.corners[OUTLINE_LEFT];
        float height = this.corners[OUTLINE_BOTTOM] - this.corners[OUTLINE_TOP];

        canvas.fillRectangle(this.corners[OUTLINE_LEFT], this.corners[OUTLINE_TOP], width, height, color & COLOR_ALPHA_MASK | LOCATION_FILL_ALPHA);
        drawFrame(canvas, this.corners[OUTLINE_LEFT], this.corners[OUTLINE_TOP], width, height, color);
    }

    private void drawMarks(@NotNull Canvas canvas, @NotNull ViewTransform viewport, @NotNull Marks marks) {
        GridTopology grid = this.map.getTileGrid();

        if (!marks.decals.isEmpty()) {
            this.decals.draw(viewport, marks.decals, DECAL_GHOST_COLOR);
        }

        if (marks.area != null) {
            this.drawArea(canvas, viewport, marks.area, BRUSH_COLOR);
        }

        for (int[] cells : marks.cells) {
            viewport.outlineOnScreen(cells[0] * grid.getCellWidth(), cells[1] * grid.getCellHeight(),
                                     (cells[2] + 1) * grid.getCellWidth(), (cells[3] + 1) * grid.getCellHeight(), this.corners);
            canvas.fillRectangle(this.corners[OUTLINE_LEFT], this.corners[OUTLINE_TOP],
                                 this.corners[OUTLINE_RIGHT] - this.corners[OUTLINE_LEFT], this.corners[OUTLINE_BOTTOM] - this.corners[OUTLINE_TOP],
                                 BRUSH_COLOR & COLOR_ALPHA_MASK | PAINT_FILL_ALPHA);
        }

        if (marks.brushSize <= 0) {
            return;
        }

        viewport.outlineOnScreen(marks.brushLeft * grid.getCellWidth(), marks.brushTop * grid.getCellHeight(),
                                 (marks.brushLeft + marks.brushSize) * grid.getCellWidth(), (marks.brushTop + marks.brushSize) * grid.getCellHeight(),
                                 this.corners);
        drawFrame(canvas, this.corners[OUTLINE_LEFT], this.corners[OUTLINE_TOP],
                  this.corners[OUTLINE_RIGHT] - this.corners[OUTLINE_LEFT], this.corners[OUTLINE_BOTTOM] - this.corners[OUTLINE_TOP], BRUSH_COLOR);
    }

    /**
     * Writes the outline of a cell on the screen.
     */
    private void outlineCell(@NotNull ViewTransform viewport, @NotNull GridTopology grid, int column, int row) {
        viewport.outlineOnScreen(column * grid.getCellWidth(), row * grid.getCellHeight(),
                                 (column + 1) * grid.getCellWidth(), (row + 1) * grid.getCellHeight(), this.corners);
    }


    /**
     * Frees the uploaded tileset and decal pictures.
     */
    @Override
    public void close() {
        IgnoreException.execute(
                this::closeSmog
        );
        IgnoreException.execute(
                this.decals::close
        );
        IgnoreException.execute(
                this.pool::close
        );
    }
}
