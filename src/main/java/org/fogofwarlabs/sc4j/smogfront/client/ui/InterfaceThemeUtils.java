package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.text.Font;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.ButtonStyle;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.StyleKey;
import org.jetbrains.annotations.NotNull;

/**
 * Holds the style keys the game's menus add to the engine's: the fonts of headings and titles, the scale a theme lays out at and the styles of
 * the tab and small buttons.
 */
public final class InterfaceThemeUtils {
    /**
     * The font of section headings, tabs and the wide buttons.
     */
    public static final @NotNull StyleKey<Font> HEADING_FONT = StyleKey.of("smogfront-heading-font", null);
    /**
     * The font of titles and banners.
     */
    public static final @NotNull StyleKey<Font> DISPLAY_FONT = StyleKey.of("smogfront-display-font", null);
    /**
     * The font of the entries of the title screen.
     */
    public static final @NotNull StyleKey<Font> ENTRY_FONT = StyleKey.of("smogfront-entry-font", null);
    /**
     * The font of the titles of panels and of the names in a list.
     */
    public static final @NotNull StyleKey<Font> NAME_FONT = StyleKey.of("smogfront-name-font", null);
    /**
     * The scale the theme's sizes are given at ({@link InterfaceScale}).
     */
    public static final @NotNull StyleKey<Float> SCALE = StyleKey.of("smogfront-scale", 1f);
    /**
     * The style of a tab of a row of tabs.
     */
    public static final @NotNull StyleKey<ButtonStyle> TAB = StyleKey.of("smogfront-tab", null);
    /**
     * The style of a small button of a row of a panel.
     */
    public static final @NotNull StyleKey<ButtonStyle> SMALL = StyleKey.of("smogfront-small-button", null);
    /**
     * The style of an entry of the title screen, a large line of text.
     */
    public static final @NotNull StyleKey<ButtonStyle> ENTRY = StyleKey.of("smogfront-entry", null);
    /**
     * The style of an entry of a band of links, a line of text.
     */
    public static final @NotNull StyleKey<ButtonStyle> LINK = StyleKey.of("smogfront-link", null);
    /**
     * The style of a row of a list to choose from.
     */
    public static final @NotNull StyleKey<ButtonStyle> ROW = StyleKey.of("smogfront-row", null);

    private InterfaceThemeUtils() {
    }
}
