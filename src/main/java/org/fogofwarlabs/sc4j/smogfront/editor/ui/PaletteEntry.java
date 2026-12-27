package org.fogofwarlabs.sc4j.smogfront.editor.ui;

import org.jetbrains.annotations.NotNull;

/**
 * Holds one tile of a {@link PicturePalette}: the id the editor knows it by, the name it shows and finds it by, a group it is listed under, and
 * the drawer of its picture.
 */
public final class PaletteEntry {
    private final @NotNull String id;
    private final @NotNull String name;
    private final @NotNull String group;
    private final @NotNull PictureDrawer picture;

    /**
     * Creates a {@link PaletteEntry} instance.
     *
     * @param id      the id
     * @param name    the shown name
     * @param group   the name of the group, empty for none
     * @param picture draws the picture
     */
    public PaletteEntry(@NotNull String id, @NotNull String name, @NotNull String group, @NotNull PictureDrawer picture) {
        this.id      = id;
        this.name    = name;
        this.group   = group;
        this.picture = picture;
    }


    /**
     * @return the id
     */
    public @NotNull String getId() {
        return this.id;
    }

    /**
     * @return the shown name
     */
    public @NotNull String getName() {
        return this.name;
    }

    /**
     * @return the name of the group, empty for none
     */
    public @NotNull String getGroup() {
        return this.group;
    }

    /**
     * @return the drawer of the picture
     */
    public @NotNull PictureDrawer getPicture() {
        return this.picture;
    }
}
