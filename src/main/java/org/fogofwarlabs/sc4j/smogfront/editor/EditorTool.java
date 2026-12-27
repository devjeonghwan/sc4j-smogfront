package org.fogofwarlabs.sc4j.smogfront.editor;

import org.jetbrains.annotations.NotNull;

/**
 * Names the tools of the map editor in the order of the toolbar: what a left click or drag on the map does.
 */
public enum EditorTool {
    /**
     * Selects what stands on the map, moves, copies and removes it, and changes the bounds of locations.
     */
    SELECT(EditorText.TOOL_SELECT, "select"),
    /**
     * Paints the ground of the cells under the brush and lays their tiles.
     */
    GROUND(EditorText.TOOL_GROUND, "ground"),
    /**
     * Paints the level of the smog basins of the cells under the brush.
     */
    SMOG(EditorText.TOOL_SMOG, "smog"),
    /**
     * Places the units of a player.
     */
    UNITS(EditorText.TOOL_UNITS, "units"),
    /**
     * Places the map objects the neutral slot owns: husks, vents and stacks.
     */
    OBJECTS(EditorText.TOOL_OBJECTS, "objects"),
    /**
     * Places decals.
     */
    DECALS(EditorText.TOOL_DECALS, "decals"),
    /**
     * Sets the start location of a player.
     */
    STARTS(EditorText.TOOL_STARTS, "starts"),
    /**
     * Draws the locations of the map, the named rectangles its triggers refer to.
     */
    LOCATIONS(EditorText.TOOL_LOCATIONS, "locations");

    private final @NotNull EditorText text;
    private final @NotNull String icon;

    EditorTool(@NotNull EditorText text, @NotNull String icon) {
        this.text = text;
        this.icon = icon;
    }

    /**
     * @return the shown name of the tool
     */
    public @NotNull EditorText getText() {
        return this.text;
    }

    /**
     * @return the name of the tool's icon
     */
    public @NotNull String getIcon() {
        return this.icon;
    }
}
