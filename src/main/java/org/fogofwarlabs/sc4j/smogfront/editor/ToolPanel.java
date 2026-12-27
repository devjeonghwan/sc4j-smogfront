package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.base.json.JsonObjectReader;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.Container;
import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.map.RectangleRegion;
import org.fogofwarlabs.sc4j.engine.resource.RawFile;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.engine.resource.ResourceTypes;
import org.fogofwarlabs.sc4j.engine.resource.graphics.TilesetLegend;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.SurfaceGlints;
import org.fogofwarlabs.sc4j.smogfront.client.menu.SetupScene;
import org.fogofwarlabs.sc4j.smogfront.editor.item.LocationItem;
import org.fogofwarlabs.sc4j.smogfront.editor.item.MapItem;
import org.fogofwarlabs.sc4j.smogfront.editor.ui.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Fills the left dock with the palette of the chosen tool: the grounds and the smog levels as pictures with the brush size, the units of every
 * faction and the map objects as pictures with the player's colour swatches, the decal pictures, the swatches of the starts, and the list of the
 * locations for the select and locations tools. The panel builds itself again when the tool or the map changes.
 */
public final class ToolPanel extends Container {
    private static final float FILL_HEIGHT = -1;
    private static final int NO_TILE = -1;

    private static final int PLAIN_GROUND = 1;
    private static final int SMOG_COLOR = 0xB4A07800;
    private static final int SMOG_ALPHA_PER_LEVEL = 18;
    private static final int OPAQUE_ALPHA = 0xFF;

    private static final @NotNull String SURFACE_CODE = "code";
    private static final @NotNull String SURFACE_STREAK = "streak";
    private static final @NotNull String SURFACE_BUBBLE = "bubble";

    private static final float STREAK_WIDTH = 0.5f;
    private static final float STREAK_ASPECT = 3;
    private static final float FIRST_STREAK_LEFT = 0.12f;
    private static final float FIRST_STREAK_TOP = 0.22f;
    private static final float SECOND_STREAK_LEFT = 0.38f;
    private static final float SECOND_STREAK_TOP = 0.62f;
    private static final int STREAK_TINT = 0xFFFFFF60;

    private static final float BUBBLE_SIZE = 0.16f;
    private static final float BUBBLE_LEFT = 0.62f;
    private static final float BUBBLE_TOP = 0.3f;
    private static final int BUBBLE_TINT = 0xFFFFFF90;

    /**
     * Holds the surface effect of one ground: its code and the pictures of the streaks and bubbles.
     */
    private static final class Surface {
        private final char code;
        private final @NotNull ResourceKey streak;
        private final @NotNull ResourceKey bubble;

        private Surface(char code, @NotNull ResourceKey streak, @NotNull ResourceKey bubble) {
            this.code   = code;
            this.streak = streak;
            this.bubble = bubble;
        }
    }


    private final @NotNull SmogfrontClient shared;
    private final @NotNull EditorSkin skin;
    private final @NotNull EditorSession session;
    private final @NotNull Supplier<@Nullable EditorView> view;
    private final @NotNull ItemCatalog catalog;
    private final @NotNull MapArea mapArea;

    private final @NotNull List<@NotNull Widget> rows;
    private final @NotNull List<@NotNull Float> heights;

    private @Nullable EditorTool builtTool;
    private @Nullable EditorMap builtMap;
    private int builtSlots;

    private @Nullable ListView locations;
    private @NotNull List<@NotNull RectangleRegion> listedLocations;

    /**
     * Creates a {@link ToolPanel} instance.
     *
     * @param shared  the shared services of the game's scenes
     * @param skin    the skin
     * @param session the session
     * @param view    gives the view of the map, which draws tiles
     * @param catalog the lists and pictures of what the editor places
     * @param mapArea the map's area, which the location list moves
     */
    public ToolPanel(@NotNull SmogfrontClient shared, @NotNull EditorSkin skin, @NotNull EditorSession session,
                     @NotNull Supplier<@Nullable EditorView> view, @NotNull ItemCatalog catalog, @NotNull MapArea mapArea) {
        this.shared  = shared;
        this.skin    = skin;
        this.session = session;
        this.view    = view;
        this.catalog = catalog;
        this.mapArea = mapArea;

        this.rows    = new ArrayList<>();
        this.heights = new ArrayList<>();

        this.builtTool  = null;
        this.builtMap   = null;
        this.builtSlots = 0;

        this.locations       = null;
        this.listedLocations = List.of();
    }


    /**
     * Builds the panel again if the tool or the map changed, and brings the list of locations up to date.
     */
    public void refresh() {
        EditorMap map = this.session.getMap();
        EditorTool tool = this.session.getOptions().getTool();

        if (tool != this.builtTool || map != this.builtMap || map.getNeutralSlot() != this.builtSlots) {
            this.build(tool, map);
        }

        this.refreshLocations();
    }

    private void build(@NotNull EditorTool tool, @NotNull EditorMap map) {
        EditorTexts texts = this.session.getTexts();
        EditorOptions options = this.session.getOptions();

        this.builtTool  = tool;
        this.builtMap   = map;
        this.builtSlots = map.getNeutralSlot();
        this.locations  = null;

        this.rows.clear();
        this.heights.clear();
        this.removeAll();

        switch (tool) {
            case SELECT, LOCATIONS -> this.addLocations(texts);
            case GROUND -> {
                this.addBrush(texts, tool);
                this.addFill(this.createPalette(texts, this.createGroundEntries(texts), String.valueOf(options.getGround()),
                                                entry -> options.setGround(entry.getId().charAt(0))));
            }
            case SMOG -> {
                this.addBrush(texts, tool);
                this.addFill(this.createPalette(texts, this.createSmogEntries(texts), String.valueOf(options.getSmogLevel()),
                                                entry -> options.setSmogLevel(Integer.parseInt(entry.getId()))));
            }
            case UNITS -> {
                this.addPlayers(texts);
                this.addFill(this.createPalette(texts, this.createUnitEntries(), this.findUnitId(options.getUnitType()),
                                                entry -> options.setUnitType(this.catalog.findType(entry.getId()))));
            }
            case OBJECTS -> this.addFill(this.createPalette(texts, this.createObjectEntries(), this.findUnitId(options.getObjectType()),
                                                            entry -> options.setObjectType(this.catalog.findType(entry.getId()))));
            case DECALS -> this.addFill(this.createPalette(texts, this.createDecalEntries(texts), this.findDecalId(),
                                                           entry -> options.setDecal(ResourceKey.of(entry.getId()))));
            case STARTS -> this.addPlayers(texts);
        }

        this.chooseDefaults();
        this.placeRows();
    }

    /**
     * Chooses the first unit, object and decal when none is chosen, so that each tool places something at once.
     */
    private void chooseDefaults() {
        EditorOptions options = this.session.getOptions();

        if (options.getUnitType() == null) {
            List<UnitType> types = this.catalog.listUnitTypes();

            if (!types.isEmpty()) {
                options.setUnitType(types.getFirst());
            }
        }

        if (options.getObjectType() == null) {
            List<UnitType> types = this.catalog.listObjectTypes();

            if (!types.isEmpty()) {
                options.setObjectType(types.getFirst());
            }
        }

        if (options.getDecal() == null) {
            List<ResourceKey> keys = this.catalog.listDecals();

            if (!keys.isEmpty()) {
                options.setDecal(keys.getFirst());
            }
        }
    }

    private void addRow(@NotNull Widget widget, float height) {
        this.rows.add(widget);
        this.heights.add(height);
        this.add(widget);
    }

    private void addFill(@NotNull Widget widget) {
        this.addRow(widget, FILL_HEIGHT);
    }

    private void addCaption(@NotNull String text) {
        this.addRow(new TextLabel(this.skin, text), this.skin.getRowHeight());
    }

    private void addBrush(@NotNull EditorTexts texts, @NotNull EditorTool tool) {
        EditorOptions options = this.session.getOptions();
        ToolBar modes = new ToolBar(this.skin);

        for (PaintMode mode : PaintMode.values()) {
            modes.addToggle(mode == PaintMode.BRUSH ? tool.getIcon() : mode.getIcon(), texts.get(mode.getText()), () -> options.setPaintMode(mode),
                            () -> options.getPaintMode() == mode);
        }

        modes.addSeparator();

        for (BrushShape shape : BrushShape.values()) {
            modes.addToggle(shape.getIcon(), texts.get(shape.getText()), () -> options.setBrushShape(shape), () -> options.getBrushShape() == shape);
        }

        this.addCaption(texts.get(EditorText.PAINT));
        this.addRow(modes, this.skin.getToolButtonSize() + this.skin.getGap());
        this.addCaption(texts.get(EditorText.BRUSH));
        this.addRow(new SliderField(this.skin, EditorOptions.MINIMUM_BRUSH, EditorOptions.MAXIMUM_BRUSH, options.getBrushSize(),
                                    size -> texts.format(EditorText.SIZE_VALUE, size, size), options::setBrushSize), this.skin.getRowHeight());
    }

    private void addPlayers(@NotNull EditorTexts texts) {
        EditorMap map = this.session.getMap();
        List<Integer> colors = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        List<String> tooltips = new ArrayList<>();

        for (int slot = 0; slot < map.getNeutralSlot(); slot++) {
            colors.add(SetupScene.getColor(slot));
            labels.add(String.valueOf(slot + 1));
            tooltips.add(texts.format(EditorText.PLAYER_NUMBER, slot + 1));
        }

        SwatchRow swatches = new SwatchRow(this.skin, colors, labels, tooltips, this.session.getOptions().getPlayer(),
                                           slot -> this.session.getOptions().setPlayer(slot));

        this.addCaption(texts.get(EditorText.PLAYER));
        this.addRow(swatches, swatches.getPreferredHeight());
    }

    private void addLocations(@NotNull EditorTexts texts) {
        ListView list = new ListView(this.skin);

        list.setEmptyText(texts.get(EditorText.NO_LOCATIONS));
        list.setOnSelected(index -> this.showLocation(index, false));
        list.setOnActivated(index -> this.showLocation(index, true));

        this.listedLocations = List.of();
        this.locations       = list;

        this.addCaption(texts.get(EditorText.TOOL_LOCATIONS));
        this.addFill(list);
    }

    private void showLocation(int index, boolean center) {
        if (index < 0 || index >= this.listedLocations.size()) {
            return;
        }

        LocationItem item = new LocationItem(this.listedLocations.get(index));

        this.session.select(List.<MapItem>of(item));

        if (center) {
            this.mapArea.centerOn(item.getX(), item.getY());
        }
    }

    private void refreshLocations() {
        ListView list = this.locations;
        List<RectangleRegion> current = this.session.getMap().getLocations();

        if (list == null) {
            return;
        }

        if (!current.equals(this.listedLocations)) {
            List<ListEntry> entries = new ArrayList<>();

            for (RectangleRegion location : current) {
                entries.add(ListEntry.of(location.getName()));
            }

            this.listedLocations = List.copyOf(current);

            list.setEntries(entries);
        }

        int chosen = ListView.NO_SELECTION;

        for (int index = 0; index < this.listedLocations.size(); index++) {
            if (this.session.getSelection().containsValue(this.listedLocations.get(index))) {
                chosen = index;
            }
        }

        if (chosen != list.getSelection()) {
            list.setSelection(chosen);
        }
    }

    private @NotNull PicturePalette createPalette(@NotNull EditorTexts texts, @NotNull List<@NotNull PaletteEntry> entries,
                                                  @Nullable String selection, @NotNull Consumer<@NotNull PaletteEntry> chosen) {
        PicturePalette palette = new PicturePalette(this.skin, texts.get(EditorText.SEARCH), chosen);

        palette.setEntries(entries);
        palette.setSelection(selection);

        return palette;
    }

    /**
     * Called after the bounds changed: lays the children out.
     */
    @Override
    protected void onBoundsChanged() {
        this.placeRows();
    }

    private void placeRows() {
        float fixed = 0;
        int fills = 0;

        for (float height : this.heights) {
            if (height < 0) {
                fills++;
            } else {
                fixed += height + this.skin.getGap();
            }
        }

        float fillHeight = fills > 0 ? Math.max(this.skin.getRowHeight(), (this.getHeight() - fixed) / fills) : 0;
        float top = 0;

        for (int index = 0; index < this.rows.size(); index++) {
            float height = this.heights.get(index) < 0 ? fillHeight : this.heights.get(index);

            this.rows.get(index).setBounds(0, top, this.getWidth(), height);
            top += height + this.skin.getGap();
        }
    }


    private @NotNull List<@NotNull PaletteEntry> createGroundEntries(@NotNull EditorTexts texts) {
        String tileset = this.session.getMap().getTilesetName();
        TilesetLegend legend = this.loadLegend(tileset);
        Surface surface = this.readSurface(tileset);
        List<PaletteEntry> entries = new ArrayList<>();

        for (char code : EditorTexts.GROUND_ORDER.toCharArray()) {
            int tile = legend != null && legend.hasCode(code) ? legend.getTile(code, 0) : NO_TILE;
            Surface shownSurface = surface != null && surface.code == code ? surface : null;

            entries.add(new PaletteEntry(String.valueOf(code), texts.getGroundName(tileset, code), "", (canvas, x, y, size) -> {
                EditorView shown = this.view.get();

                if (shown != null) {
                    shown.drawTile(canvas, tile, x, y, size);
                }

                if (shownSurface != null) {
                    this.drawSurface(canvas, shownSurface, x, y, size);
                }
            }));
        }

        return entries;
    }

    /**
     * Reads the surface effect a tileset declares for one ground in its JSON: the streaks of light and bubbles the game draws over it.
     */
    private @Nullable Surface readSurface(@NotNull String tileset) {
        try {
            ResourceKey key = ResourceKey.of(tileset);

            if (!this.shared.getContent().getPack().contains(ResourceTypes.FILE, key)) {
                return null;
            }

            RawFile file = this.shared.getContent().getPack().load(ResourceTypes.FILE, key);
            JsonObjectReader surface = JsonObjectReader.parse(file.getContentBuffer(), file.getLocation()).findObject(SurfaceGlints.SURFACE_FIELD);

            if (surface == null || surface.getText(SURFACE_CODE).length() != 1) {
                return null;
            }

            return new Surface(surface.getText(SURFACE_CODE).charAt(0), ResourceKey.of(surface.getText(SURFACE_STREAK)),
                               ResourceKey.of(surface.getText(SURFACE_BUBBLE)));
        } catch (IOException | RuntimeException exception) {
            return null;
        }
    }

    /**
     * Draws a still picture of a ground's surface effect over its swatch: two streaks of light and a bubble.
     */
    private void drawSurface(@NotNull Canvas canvas, @NotNull Surface surface, float x, float y, float size) {
        float streakWidth = size * STREAK_WIDTH;
        float streakHeight = streakWidth / STREAK_ASPECT;
        float bubble = size * BUBBLE_SIZE;

        this.skin.drawPicture(canvas, surface.streak, x + size * FIRST_STREAK_LEFT, y + size * FIRST_STREAK_TOP,
                              streakWidth, streakHeight, STREAK_TINT);
        this.skin.drawPicture(canvas, surface.streak, x + size * SECOND_STREAK_LEFT, y + size * SECOND_STREAK_TOP,
                              streakWidth, streakHeight, STREAK_TINT);
        this.skin.drawPicture(canvas, surface.bubble, x + size * BUBBLE_LEFT, y + size * BUBBLE_TOP, bubble, bubble, BUBBLE_TINT);
    }

    private @Nullable TilesetLegend loadLegend(@NotNull String tileset) {
        try {
            return this.shared.getContent().getPack().load(ResourceTypes.TILESET_LEGEND, ResourceKey.of(tileset));
        } catch (IOException | RuntimeException exception) {
            return null;
        }
    }

    private @NotNull List<@NotNull PaletteEntry> createSmogEntries(@NotNull EditorTexts texts) {
        List<PaletteEntry> entries = new ArrayList<>();
        String tileset = this.session.getMap().getTilesetName();
        TilesetLegend legend = this.loadLegend(tileset);
        int plain = legend != null ? legend.getTile(EditorTexts.GROUND_ORDER.charAt(PLAIN_GROUND), 0) : NO_TILE;

        for (int level = 0; level <= EditorMapCodec.SMOG_LEVELS; level++) {
            int shownLevel = level;
            String name = level == 0 ? texts.get(EditorText.SMOG_NONE) : texts.format(EditorText.LEVEL_VALUE, level);

            entries.add(new PaletteEntry(String.valueOf(level), name, "", (canvas, x, y, size) -> {
                EditorView shown = this.view.get();

                if (shown != null) {
                    shown.drawTile(canvas, plain, x, y, size);
                }

                if (shownLevel > 0) {
                    canvas.fillRectangle(x, y, size, size, SMOG_COLOR | Math.min(OPAQUE_ALPHA, shownLevel * SMOG_ALPHA_PER_LEVEL));
                }
            }));
        }

        return entries;
    }

    private @NotNull List<@NotNull PaletteEntry> createUnitEntries() {
        EditorOptions options = this.session.getOptions();
        List<PaletteEntry> entries = new ArrayList<>();

        for (UnitType type : this.catalog.listUnitTypes()) {
            String faction = this.catalog.getFactionName(type);
            String group = this.catalog.isForm(type) ? this.session.getTexts().format(EditorText.FORMS_GROUP, faction) : faction;

            entries.add(new PaletteEntry(this.findUnitId(type), this.catalog.getName(type), group,
                                         (canvas, x, y, size) -> this.catalog.drawUnit(canvas, type, options.getPlayer(), x, y, size)));
        }

        return entries;
    }

    private @NotNull List<@NotNull PaletteEntry> createObjectEntries() {
        EditorOptions options = this.session.getOptions();
        List<PaletteEntry> entries = new ArrayList<>();

        for (UnitType type : this.catalog.listObjectTypes()) {
            entries.add(new PaletteEntry(this.findUnitId(type), this.shared.getTexts().getName(type), "",
                                         (canvas, x, y, size) -> this.catalog.drawSprite(canvas, type, options.getPlayer(), x, y, size)));
        }

        return entries;
    }

    private @NotNull List<@NotNull PaletteEntry> createDecalEntries(@NotNull EditorTexts texts) {
        List<PaletteEntry> entries = new ArrayList<>();

        for (ResourceKey key : this.catalog.listDecals()) {
            entries.add(new PaletteEntry(key.getName(), texts.getDecalName(key.getName()), "",
                                         (canvas, x, y, size) -> this.catalog.drawDecal(canvas, key, x, y, size)));
        }

        return entries;
    }

    private @Nullable String findUnitId(@Nullable UnitType type) {
        return type != null ? type.getId().toString() : null;
    }

    private @Nullable String findDecalId() {
        ResourceKey decal = this.session.getOptions().getDecal();

        return decal != null ? decal.getName() : null;
    }
}
