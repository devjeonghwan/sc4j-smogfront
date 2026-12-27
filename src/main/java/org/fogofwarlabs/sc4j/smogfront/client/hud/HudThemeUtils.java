package org.fogofwarlabs.sc4j.smogfront.client.hud;

import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.BoxStyle;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.StyleKey;
import org.fogofwarlabs.sc4j.smogfront.client.ui.InterfaceTextures;
import org.fogofwarlabs.sc4j.smogfront.client.ui.PaletteUtils;
import org.jetbrains.annotations.NotNull;

/**
 * Holds the style keys the game's HUD adds to the engine's and the menus': the box of a portrait, the flat well of the console's
 * sections, the frame and the fonts of the boxes over the game's view, the accent of the person's faction and the soft textures of the interface.
 */
public final class HudThemeUtils {
    /**
     * The box behind the portrait of a single selected unit.
     */
    public static final @NotNull StyleKey<BoxStyle> PORTRAIT = StyleKey.of("smogfront-hud-portrait", null);
    /**
     * The flat well the console draws around the minimap and around the selection panel with the queue.
     */
    public static final @NotNull StyleKey<BoxStyle> WELL = StyleKey.of("smogfront-hud-well", null);
    /**
     * The frame of the boxes over the game's view, which keeps its corners and its surface at any size.
     */
    public static final @NotNull StyleKey<BoxStyle> FRAME = StyleKey.of("smogfront-hud-frame", null);
    /**
     * The font of the title of a box over the game's view.
     */
    public static final @NotNull StyleKey<Font> BOX_TITLE_FONT = StyleKey.of("smogfront-hud-box-title-font", null);
    /**
     * The font of the countdown over the game's view.
     */
    public static final @NotNull StyleKey<Font> COUNTDOWN_FONT = StyleKey.of("smogfront-hud-countdown-font", null);
    /**
     * The font of the text in a box over the game's view.
     */
    public static final @NotNull StyleKey<Font> BOX_FONT = StyleKey.of("smogfront-hud-box-font", null);
    /**
     * The accent colour of the faction of the HUD, packed {@code 0xRRGGBBAA}.
     */
    public static final @NotNull StyleKey<Integer> ACCENT = StyleKey.of("smogfront-hud-accent", PaletteUtils.AMBER);
    /**
     * The soft textures of the interface, for glows and shades.
     */
    public static final @NotNull StyleKey<InterfaceTextures> TEXTURES = StyleKey.of("smogfront-hud-textures", null);

    private HudThemeUtils() {
    }
}
