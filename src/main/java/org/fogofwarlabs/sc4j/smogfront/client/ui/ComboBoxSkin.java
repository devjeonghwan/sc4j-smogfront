package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.text.TextCutUtils;
import org.fogofwarlabs.sc4j.engine.client.ui.ComboBox;
import org.fogofwarlabs.sc4j.engine.client.ui.FieldSkinUtils;
import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.WidgetSkin;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Draws the drop-down boxes of the menus: a field with the chosen entry and a chevron that lights up under the pointer, and below it, while
 * open, the list of entries on a raised plate with the chosen one marked. The entries of a {@link SwatchBox} show as patches of their colours.
 */
public final class ComboBoxSkin implements WidgetSkin<ComboBox> {
    private static final float TEXT_INSET = 8;
    private static final float CHEVRON_SIZE = 4;
    private static final float CHEVRON_THICKNESS = 1.5f;
    private static final float CHEVRON_ROOM = 22;
    private static final float SHADOW_SIZE = 10;
    private static final float SHADOW_ALPHA = 0.6f;
    private static final float SWATCH_INSET = 7;
    private static final float HALF = 0.5f;

    private static final int SHADOW_COLOR = 0x000000FF;
    private static final int LIST_FILL = 0x1A1612F8;

    private final @NotNull InterfaceTextures textures;
    private final @NotNull HoverFades fades;

    private final @NotNull StringBuilder shown;

    /**
     * Creates a {@link ComboBoxSkin} instance.
     *
     * @param textures the interface textures
     * @param fades    the fades of the highlights
     */
    public ComboBoxSkin(@NotNull InterfaceTextures textures, @NotNull HoverFades fades) {
        this.textures = textures;
        this.fades    = fades;

        this.shown = new StringBuilder();
    }

    /**
     * Draws the widget itself, without its children.
     *
     * @param canvas the canvas that draws, between its begin and end
     * @param theme  the theme the widget draws in
     * @param box    the widget
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    public void draw(@NotNull Canvas canvas, @NotNull Theme theme, @NotNull ComboBox box, float x, float y) {
        float scale = theme.getSize(InterfaceThemeUtils.SCALE);
        float width = box.getWidth();
        float height = box.getHeight();
        float fade = this.fades.getFade(box, box.isEnabled() && (box.isHovered() || box.isOpen()));
        float inset = TEXT_INSET * scale;
        float room = CHEVRON_ROOM * scale;
        List<String> entries = box.getEntries();
        String text = box.getSelection() >= 0 && box.getSelection() < entries.size() ? entries.get(box.getSelection()) : "";
        Font font = theme.get(Widget.FONT);
        int color = box.isEnabled() ? PaletteUtils.mix(PaletteUtils.TEXT, PaletteUtils.AMBER_BRIGHT, fade) : PaletteUtils.TEXT_MUTED;

        FieldSkinUtils.drawBackground(canvas, theme, x, y, width, height);

        if (fade > 0) {
            canvas.fillRectangle(x, y, width, height, PaletteUtils.fade(PaletteUtils.FIELD_HOVER, fade));
        }

        if (box instanceof SwatchBox swatches) {
            this.drawSwatch(canvas, scale, swatches.getColor(box.getSelection()), x, y, width - room + inset, height);
        } else {
            this.shown.setLength(0);
            this.shown.append(text);
            TextCutUtils.cut(font, this.shown, width - inset - room);
            font.draw(canvas, this.shown, x + inset, y + (height - font.getLineHeight()) * HALF, color);
        }

        if (box.isEnabled()) {
            this.drawChevron(canvas, x + width - room * HALF, y + height * HALF, CHEVRON_SIZE * scale, CHEVRON_THICKNESS * scale,
                             PaletteUtils.mix(PaletteUtils.TEXT_SECONDARY, PaletteUtils.AMBER, fade), box.isOpen());
        }

        FieldSkinUtils.drawOutline(canvas, theme, x, y, width, height, box.isFocused());
    }

    private void drawSwatch(@NotNull Canvas canvas, float scale, int color, float x, float y, float width, float height) {
        float inset = SWATCH_INSET * scale;

        canvas.fillRectangle(x + inset, y + inset, width - 2 * inset, height - 2 * inset, color);
        canvas.drawRectangle(x + inset, y + inset, width - 2 * inset, height - 2 * inset, 1, PaletteUtils.INK);
    }

    private void drawChevron(@NotNull Canvas canvas, float centerX, float centerY, float size, float thickness, int color, boolean open) {
        float tip = open ? -size * HALF : size * HALF;

        canvas.drawLine(centerX - size, centerY - tip, centerX, centerY + tip, thickness, color);
        canvas.drawLine(centerX, centerY + tip, centerX + size, centerY - tip, thickness, color);
    }

    /**
     * Draws the part of the widget shown over all widgets of its layer, for example an open list; called after every widget is drawn.
     * <p>
     * Draws the open list where the box opens it, below or above the box.
     *
     * @param canvas the canvas that draws, between its begin and end
     * @param theme  the theme the widget draws in
     * @param box    the widget
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     */
    @Override
    public void drawOverlay(@NotNull Canvas canvas, @NotNull Theme theme, @NotNull ComboBox box, float x, float y) {
        if (!box.isOpen()) {
            return;
        }

        float scale = theme.getSize(InterfaceThemeUtils.SCALE);
        float rowHeight = FieldSkinUtils.getRowHeight(theme);
        float width = box.getWidth();
        float listTop = y + box.getListTop();
        List<String> entries = box.getEntries();
        float listHeight = box.getListHeight();
        float shadow = SHADOW_SIZE * scale;
        float inset = TEXT_INSET * scale;
        Font font = theme.get(Widget.FONT);

        if (box.getListTop() > 0) {
            DrawUtils.drawShadeUp(canvas, this.textures, x, listTop + listHeight, width, shadow, PaletteUtils.withAlpha(SHADOW_COLOR, SHADOW_ALPHA));
        }

        canvas.fillRectangle(x, listTop, width, listHeight, LIST_FILL);

        for (int row = 0; row < entries.size(); row++) {
            float rowTop = listTop + row * rowHeight;
            boolean chosen = row == box.getSelection();

            if (chosen) {
                FieldSkinUtils.drawSelection(canvas, theme, x, rowTop, width, rowHeight);
            }

            if (box instanceof SwatchBox swatches) {
                this.drawSwatch(canvas, scale, swatches.getColor(row), x, rowTop, width, rowHeight);

                continue;
            }

            this.shown.setLength(0);
            this.shown.append(entries.get(row));
            TextCutUtils.cut(font, this.shown, width - 2 * inset);
            font.draw(canvas, this.shown, x + inset, rowTop + (rowHeight - font.getLineHeight()) * HALF,
                      chosen ? PaletteUtils.AMBER_BRIGHT : PaletteUtils.TEXT);
        }

        canvas.drawRectangle(x, listTop, width, listHeight, theme.getSize(Widget.FRAME_THICKNESS), PaletteUtils.EDGE_LIGHT);
    }
}
