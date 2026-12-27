package org.fogofwarlabs.sc4j.smogfront.client;

import org.fogofwarlabs.sc4j.engine.client.camera.ViewTransform;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.view.GameView;
import org.fogofwarlabs.sc4j.engine.client.world.layer.WorldLayer;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.map.WorldRegion;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.StandardTriggerSystem;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerSystem;
import org.fogofwarlabs.sc4j.smogfront.client.hud.MapTextFiller;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.fogofwarlabs.sc4j.smogfront.client.ui.DrawUtils;
import org.fogofwarlabs.sc4j.smogfront.client.ui.PaletteUtils;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerPresentation;
import org.fogofwarlabs.sc4j.smogfront.trigger.ViewerTriggerContext;
import org.fogofwarlabs.sc4j.smogfront.trigger.action.ShowLabelAction;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Draws the labels the triggers of a map give its locations ({@link ShowLabelAction}): the lines of the text on a dark plate, centred on the
 * location, the first line in the heading colour. A label keeps its size on the screen at every zoom.
 */
public final class MapLabelLayer implements WorldLayer {
    private static final float PADDING_SHARE = 0.35f;
    private static final float SHADOW_OFFSET = 1;
    private static final float HALF = 0.5f;
    private static final int PLATE_COLOR = 0x14120EB0;

    private final @NotNull Canvas canvas;
    private final @NotNull GameView view;
    private final @NotNull Game game;

    private final @NotNull Font font;
    private final @NotNull MapTextFiller filler;

    /**
     * Creates a {@link MapLabelLayer} instance.
     *
     * @param canvas the canvas the layer draws on
     * @param view   the read-only view of the game
     * @param game   the game
     * @param font   the font of the labels
     * @param texts  the texts of the game
     */
    public MapLabelLayer(@NotNull Canvas canvas, @NotNull GameView view, @NotNull Game game, @NotNull Font font, @NotNull GameTexts texts) {
        this.canvas = canvas;
        this.view   = view;
        this.game   = game;

        this.font   = font;
        this.filler = new MapTextFiller(game, view, texts);
    }


    /**
     * Draws the layer for a frame: the labels the viewed player sees, or every label if nobody is viewed.
     *
     * @param viewport the frame's viewport
     */
    @Override
    public void draw(@NotNull ViewTransform viewport) {
        for (ShowLabelAction label : this.game.getSystem(TriggerPresentation.KEY).getLabels()) {
            MapText text = label.getText();
            Player reader = this.findReader(label);

            if (text == null || reader == null) {
                continue;
            }

            WorldRegion region = label.getRegion();

            if (this.game.getSystem(TriggerSystem.KEY) instanceof StandardTriggerSystem triggers) {
                region = triggers.getRegions().resolve(region);
            }

            this.drawLabel(this.filler.fill(text, reader).split("\n"), viewport.worldToScreenX(region.getCenterX(), region.getCenterY()),
                           viewport.worldToScreenY(region.getCenterX(), region.getCenterY()));
        }
    }

    /**
     * Finds the player a label shows for: the viewed player, or the first player who sees the label if nobody is viewed.
     */
    private @Nullable Player findReader(@NotNull ShowLabelAction label) {
        Player viewed = this.view.findViewedPlayer();

        if (viewed != null) {
            return label.getPlayer().selects(new ViewerTriggerContext(this.game, viewed), viewed) ? viewed : null;
        }

        for (int index = 0; index < this.game.getPlayerCount(); index++) {
            Player player = this.game.getPlayer(index);

            if (label.getPlayer().selects(new ViewerTriggerContext(this.game, player), player)) {
                return player;
            }
        }

        return null;
    }

    private void drawLabel(@NotNull String @NotNull [] lines, float centerX, float centerY) {
        float lineHeight = this.font.getLineHeight();
        float padding = lineHeight * PADDING_SHARE;
        float height = lines.length * lineHeight + padding;
        float width = 0;

        for (String line : lines) {
            width = Math.max(width, this.font.measure(line));
        }

        this.canvas.fillRectangle(centerX - width * HALF - padding, centerY - height * HALF, width + 2 * padding, height, PLATE_COLOR);

        for (int index = 0; index < lines.length; index++) {
            DrawUtils.drawCentered(this.canvas, this.font, lines[index], centerX, centerY - height * HALF + padding * HALF + index * lineHeight,
                                   SHADOW_OFFSET, index == 0 ? PaletteUtils.AMBER_BRIGHT : PaletteUtils.TEXT);
        }
    }
}
