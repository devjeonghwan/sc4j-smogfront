package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.engine.map.MapModel;
import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.menu.MapDetailsUtils;
import org.fogofwarlabs.sc4j.smogfront.client.menu.MapPreview;
import org.fogofwarlabs.sc4j.smogfront.editor.ui.EditorSkin;
import org.fogofwarlabs.sc4j.smogfront.editor.ui.EditorWidget;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.CustomMapData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows the plan of a map with its size, players, tileset and mode under it, such as for the map chosen in the open dialog. The plan is
 * painted once per map and freed when another map is shown or none.
 */
public final class MapPicture extends EditorWidget {
    private static final float HALF = 0.5f;

    private final @NotNull SmogfrontClient shared;
    private final @NotNull EditorTexts texts;

    private @Nullable MapModel map;
    private @Nullable MapPreview preview;

    /**
     * Creates a {@link MapPicture} instance that shows no map.
     *
     * @param skin   the skin
     * @param shared the shared services of the game's scenes
     * @param texts  the editor's texts
     */
    public MapPicture(@NotNull EditorSkin skin, @NotNull SmogfrontClient shared, @NotNull EditorTexts texts) {
        super(skin);

        this.shared = shared;
        this.texts  = texts;

        this.map     = null;
        this.preview = null;
    }


    /**
     * Sets the shown map.
     *
     * @param map the map, or {@code null} for none
     */
    public void setMap(@Nullable MapModel map) {
        MapPreview former = this.preview;

        this.map     = map;
        this.preview = map != null ? new MapPreview(map, this.shared.getMenuSkin().findGroundColors(MapDetailsUtils.getTileset(map))) : null;

        if (former != null) {
            former.close();
        }
    }


    /**
     * Draws the widget itself, without its children: the plan of the map in a box and its facts under it.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        EditorSkin skin = this.getSkin();
        MapModel shown = this.map;
        MapPreview plan = this.preview;
        float width = this.getWidth();
        float rowHeight = skin.getRowHeight();
        List<String> lines = new ArrayList<>();

        if (shown != null) {
            GridTopology grid = shown.getTerrain().getTileGrid();

            lines.add(this.texts.format(EditorText.SIZE_VALUE, grid.getColumnCount(), grid.getRowCount()));
            lines.add(this.texts.format(EditorText.PLAYER_COUNT, shown.getStartLocations().size()));
            lines.add(this.texts.getTilesetName(MapDetailsUtils.getTileset(shown)));
            lines.add(this.texts.get(shown.find(CustomMapData.KEY) != null ? EditorText.MODE_CUSTOM : EditorText.MODE_MELEE));
        }

        float size = Math.max(0, Math.min(width, this.getHeight() - lines.size() * rowHeight - skin.getGap()));
        float left = Math.round(x + (width - size) * HALF);

        skin.drawBox(canvas, left, y, size, size, EditorSkin.FIELD, EditorSkin.LINE);

        if (plan != null && size > 2 * skin.getPadding()) {
            plan.draw(canvas, this.shared.getMenuSkin().getTextures(),
                      left + skin.getPadding(), y + skin.getPadding(), size - 2 * skin.getPadding(), List.of(), List.of(), skin.getFont());
        }

        float top = y + size + skin.getGap();

        for (String line : lines) {
            skin.drawText(canvas, line, x, top, width, rowHeight, EditorSkin.TEXT_SECONDARY);
            top += rowHeight;
        }
    }
}
