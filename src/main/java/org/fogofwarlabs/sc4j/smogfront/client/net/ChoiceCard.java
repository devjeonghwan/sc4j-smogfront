package org.fogofwarlabs.sc4j.smogfront.client.net;

import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.render.PictureRenderer;
import org.fogofwarlabs.sc4j.engine.client.render.PictureScaling;
import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.ui.Button;
import org.fogofwarlabs.sc4j.engine.client.ui.Widget;
import org.fogofwarlabs.sc4j.engine.client.ui.WidgetDrawException;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.smogfront.client.menu.MenuSkin;
import org.fogofwarlabs.sc4j.smogfront.client.ui.DrawUtils;
import org.fogofwarlabs.sc4j.smogfront.client.ui.HoverFades;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceThemeUtils;
import org.fogofwarlabs.sc4j.smogfront.client.ui.PaletteUtils;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * Shows a choice as a large card: a picture over the whole card, and at its bottom the name and a line of text. Under the pointer the picture
 * brightens and the frame lights up; a card that cannot be chosen is dark.
 */
public final class ChoiceCard extends Button {
    private static final float INSET = 28;
    private static final float LINE_GAP = 4;
    private static final float BAR_WIDTH = 4;
    private static final float BAR_GAP = 14;
    private static final float SHADE_SHARE = 0.55f;
    private static final float SHADE_ALPHA = 0.9f;
    private static final float REST_LIGHT = 0.74f;
    private static final float DISABLED_LIGHT = 0.3f;
    private static final float SHADOW_OFFSET = 2;

    private final @NotNull MenuSkin skin;
    private final @NotNull HoverFades fades;

    private final @NotNull ResourceKey picture;
    private final @NotNull String line;

    /**
     * Creates a {@link ChoiceCard} instance.
     *
     * @param skin    the look of the menus
     * @param picture the resource key of the picture
     * @param name    the name of the choice
     * @param line    the line of text below the name
     */
    public ChoiceCard(@NotNull MenuSkin skin, @NotNull ResourceKey picture, @NotNull String name, @NotNull String line) {
        super(name);

        this.skin  = skin;
        this.fades = new HoverFades();

        this.picture = picture;
        this.line    = line;
    }


    /**
     * Draws the widget itself, without its children.
     *
     * @param canvas the canvas that draws
     * @param theme  the theme
     * @param x      the widget's left edge on the canvas
     * @param y      the widget's top edge on the canvas
     * @throws WidgetDrawException if the picture cannot be read
     */
    @Override
    protected void drawWidget(@NotNull Canvas canvas, @NotNull Theme theme, float x, float y) {
        float scale = theme.getSize(InterfaceThemeUtils.SCALE);
        float width = this.getWidth();
        float height = this.getHeight();
        float shade = height * SHADE_SHARE;
        Font nameFont = theme.get(InterfaceThemeUtils.ENTRY_FONT);
        Font font = theme.get(Widget.FONT);
        boolean enabled = this.isEnabled();
        float lineTop = y + height - INSET * scale - font.getLineHeight();
        float nameTop = lineTop - LINE_GAP * scale - nameFont.getLineHeight();
        float textLeft = x + INSET * scale + (BAR_WIDTH + BAR_GAP) * scale;

        this.fades.setTime(this.skin.getTime());

        float fade = this.fades.getFade(this, enabled && (this.isHovered() || this.isFocused()));
        float light = enabled ? REST_LIGHT + (1 - REST_LIGHT) * fade : DISABLED_LIGHT;

        try {
            this.skin.drawPicture(canvas, this.picture, x, y, width, height, PictureScaling.FILL,
                                  PaletteUtils.mix(PaletteUtils.INK, PictureRenderer.OPAQUE_WHITE, light));
        } catch (IOException exception) {
            throw WidgetDrawException.create(exception, "The picture {0} cannot be drawn: {1}", this.picture, exception.getMessage());
        }

        DrawUtils.drawShadeDown(canvas, this.skin.getTextures(), x, y + height - shade, width, shade,
                                PaletteUtils.withAlpha(PaletteUtils.INK, SHADE_ALPHA));
        canvas.fillRectangle(x + INSET * scale, nameTop, BAR_WIDTH * scale, lineTop + font.getLineHeight() - nameTop,
                             enabled ? PaletteUtils.AMBER : PaletteUtils.EDGE);
        DrawUtils.drawShadowed(canvas, nameFont, this.getText(), textLeft, nameTop, SHADOW_OFFSET * scale,
                               enabled ? PaletteUtils.mix(PaletteUtils.TEXT, PaletteUtils.AMBER_BRIGHT, fade) : PaletteUtils.TEXT_MUTED);
        DrawUtils.drawShadowed(canvas, font, this.line, textLeft, lineTop, SHADOW_OFFSET * scale,
                               enabled ? PaletteUtils.TEXT_SECONDARY : PaletteUtils.TEXT_MUTED);

        canvas.drawRectangle(x, y, width, height, Math.max(1, Math.round((1 + fade) * scale)),
                             PaletteUtils.mix(PaletteUtils.EDGE, PaletteUtils.AMBER, fade));
    }
}
