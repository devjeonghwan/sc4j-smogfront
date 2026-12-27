package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.text.TextCutUtils;
import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.engine.map.MapModel;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.ui.DrawUtils;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceScale;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceThemeUtils;
import org.fogofwarlabs.sc4j.smogfront.client.ui.PaletteUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Shows a map: its plan, its name and its details ({@link MapDetailsUtils}). A view higher than wide has the plan over its width at the top and
 * the texts below; a view wider than high has the plan over its height at the left and the texts at the right.
 */
public final class MapView extends Widget {
    /**
     * The height of the name and the details below a plan at the scale {@code 1}.
     */
    public static final int TEXT_HEIGHT = 124;

    private static final float NAME_GAP = 8;
    private static final float SIDE_GAP = 16;
    private static final float SHADOW_OFFSET = 1;
    private static final float HALF = 0.5f;

    private final @NotNull SmogfrontClient shared;
    private final @NotNull StringBuilder shown;

    private @NotNull String notice;
    private @Nullable MapModel map;
    private @NotNull List<@NotNull Integer> startColors;
    private @NotNull List<@NotNull String> startLabels;

    /**
     * Creates a {@link MapView} instance without a map.
     *
     * @param shared the shared services of the game's scenes
     */
    public MapView(@NotNull SmogfrontClient shared) {
        this.shared = shared;
        this.shown  = new StringBuilder();

        this.notice      = "";
        this.map         = null;
        this.startColors = List.of();
        this.startLabels = List.of();
    }

    /**
     * Sets the line shown in the place of the plan while there is no map.
     *
     * @param notice the line
     */
    public void setNotice(@NotNull String notice) {
        this.notice = notice;
    }

    /**
     * Sets the map, with plain start locations.
     *
     * @param map the map, or {@code null} for none
     */
    public void setMap(@Nullable MapModel map) {
        this.map         = map;
        this.startColors = List.of();
        this.startLabels = List.of();
    }

    /**
     * Sets the marks of the start locations.
     *
     * @param colors the packed colour of each start location in the map's order, {@code 0} for one nobody plays
     * @param labels the label of each start location in the map's order
     */
    public void setStarts(@NotNull List<@NotNull Integer> colors, @NotNull List<@NotNull String> labels) {
        this.startColors = List.copyOf(colors);
        this.startLabels = List.copyOf(labels);
    }


    /**
     * Draws the widget itself, without its children.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        MenuSkin skin = this.shared.getMenuSkin();
        InterfaceScale scale = InterfaceScale.of(theme);
        Font nameFont = theme.get(InterfaceThemeUtils.NAME_FONT);
        MapModel current = this.map;
        boolean wide = this.getWidth() > this.getHeight();
        float size = Math.min(this.getWidth(), this.getHeight());
        float textLeft = wide ? x + size + scale.of(SIDE_GAP) : x;
        float textTop = wide ? y : y + size + scale.of(NAME_GAP);
        float textWidth = x + this.getWidth() - textLeft;

        canvas.fillRectangle(x, y, size, size, PaletteUtils.INK);

        if (current == null) {
            Font font = theme.get(Widget.FONT);

            canvas.drawRectangle(x, y, size, size, 1, PaletteUtils.EDGE);
            DrawUtils.drawCentered(canvas, font, this.notice, x + size * HALF, y + (size - font.getLineHeight()) * HALF, scale.of(SHADOW_OFFSET),
                                   PaletteUtils.TEXT_MUTED);

            return;
        }

        skin.getPreview(current).draw(canvas, skin.getTextures(), x, y, size, this.startColors, this.startLabels, theme.get(Widget.FONT));

        this.shown.setLength(0);
        this.shown.append(this.shared.getTexts().getMapName(current.getName()));
        TextCutUtils.cut(nameFont, this.shown, textWidth);

        DrawUtils.drawShadowed(canvas, nameFont, this.shown, textLeft, textTop, scale.of(SHADOW_OFFSET), PaletteUtils.AMBER_BRIGHT);
        MapDetailsUtils.draw(canvas, skin, this.shared.getTexts(), scale, current, textLeft, textTop + nameFont.getLineHeight() + scale.of(NAME_GAP),
                             textWidth);
    }
}
