package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.engine.app.SceneClient;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.ui.UiLayer;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.sound.SmogfrontSounds;
import org.fogofwarlabs.sc4j.smogfront.client.ui.DrawUtils;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceScale;
import org.fogofwarlabs.sc4j.smogfront.client.ui.PaletteUtils;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * Shows a menu that fills the window ({@link MenuPage}): the bands of its header and footer run to the edges of the window, the page stands at
 * its centre.
 */
public abstract class PageScene extends MenuScene {
    private static final float SHADE = 0.45f;
    private static final float BAND_ALPHA = 0.82f;
    private static final float SHADOW_HEIGHT = 14;
    private static final float SHADOW_ALPHA = 0.5f;
    private static final float LIGHT_WIDTH = 520;
    private static final float LIGHT_ALPHA = 0.16f;
    private static final float HALF = 0.5f;

    /**
     * Creates a {@link PageScene} instance that is not open.
     *
     * @param shared the shared services of the game's scenes
     */
    protected PageScene(@NotNull SmogfrontClient shared) {
        super(shared);
    }


    /**
     * Returns how much the backdrop behind the menu is darkened.
     *
     * @return the shade, {@code 0} (not at all) to {@code 1}
     */
    @Override
    protected float getShade() {
        return SHADE;
    }

    /**
     * Opens the scene and loads what it shows. A switcher calls it before the next {@link #update} each time it switches to the scene or covers a
     * scene with it, also when the scene is already open.
     * <p>
     * Creates the layer of the menu and plays the sound of an opening menu.
     *
     * @param context the client's shared services
     */
    @Override
    public void open(@NotNull SceneClient context) {
        super.open(context);

        this.getShared().getSounds().playInterface(SmogfrontSounds.MENU_OPEN);
    }

    /**
     * Draws what shows between the background and the placed layer of the menu.
     *
     * @param surface the surface
     * @param menu    the placed layer of the menu
     * @throws IOException if a resource cannot be read
     * @implSpec Draws the bands of the header and the footer over the width of the surface.
     */
    @Override
    protected void drawUnder(@NotNull Canvas surface, @NotNull UiLayer menu) throws IOException {
        MenuSkin skin = this.getShared().getMenuSkin();
        InterfaceScale scale = this.getScale();
        float width = surface.getWidth();
        float line = Math.max(1, scale.round(1));
        float headerBottom = menu.getY() + scale.of(MenuPage.HEADER_HEIGHT);
        float footerTop = menu.getY() + scale.of(MenuPage.HEIGHT - MenuPage.FOOTER_HEIGHT);
        float shadow = scale.of(SHADOW_HEIGHT);
        int band = PaletteUtils.withAlpha(PaletteUtils.INK, BAND_ALPHA);
        int shade = PaletteUtils.withAlpha(PaletteUtils.INK, SHADOW_ALPHA);

        surface.fillRectangle(0, 0, width, headerBottom, band);
        DrawUtils.drawStreak(surface, skin.getTextures(), menu.getX() - scale.of(LIGHT_WIDTH) * HALF, 0, scale.of(LIGHT_WIDTH) * 2, headerBottom,
                             PaletteUtils.withAlpha(PaletteUtils.AMBER, LIGHT_ALPHA));
        surface.fillRectangle(0, headerBottom - line, width, line, PaletteUtils.EDGE_LIGHT);
        DrawUtils.drawShadeUp(surface, skin.getTextures(), 0, headerBottom, width, shadow, shade);

        surface.fillRectangle(0, footerTop, width, surface.getHeight() - footerTop, band);
        surface.fillRectangle(0, footerTop, width, line, PaletteUtils.EDGE);
        DrawUtils.drawShadeDown(surface, skin.getTextures(), 0, footerTop - shadow, width, shadow, shade);
    }
}
