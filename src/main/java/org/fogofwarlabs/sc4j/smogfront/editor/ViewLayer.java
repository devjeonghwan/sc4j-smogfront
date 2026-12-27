package org.fogofwarlabs.sc4j.smogfront.editor;

import org.jetbrains.annotations.NotNull;

/**
 * Names the parts of the map the editor's view can hide.
 */
public enum ViewLayer {
    /**
     * The lines between the cells.
     */
    GRID(EditorText.GRID, "grid"),
    /**
     * The haze of the smog basins.
     */
    SMOG(EditorText.VIEW_SMOG, "smog"),
    /**
     * The units and map objects.
     */
    UNITS(EditorText.VIEW_UNITS, "units"),
    /**
     * The decals.
     */
    DECALS(EditorText.VIEW_DECALS, "decals"),
    /**
     * The locations.
     */
    LOCATIONS(EditorText.VIEW_LOCATIONS, "locations"),
    /**
     * A mark on the cells units cannot walk on.
     */
    WALKABLE(EditorText.VIEW_WALKABLE, "layers");

    private final @NotNull EditorText text;
    private final @NotNull String icon;

    ViewLayer(@NotNull EditorText text, @NotNull String icon) {
        this.text = text;
        this.icon = icon;
    }


    /**
     * @return the shown name
     */
    public @NotNull EditorText getText() {
        return this.text;
    }

    /**
     * @return the name of the icon
     */
    public @NotNull String getIcon() {
        return this.icon;
    }
}
