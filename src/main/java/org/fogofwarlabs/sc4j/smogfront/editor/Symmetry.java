package org.fogofwarlabs.sc4j.smogfront.editor;

import org.jetbrains.annotations.NotNull;

/**
 * Names how the map editor repeats a change on the other parts of the map: painting, placing, moving and removing make the same change at
 * each image of the place. The images of a point are found in a rectangle, the map in cells or in world units.
 */
public enum Symmetry {
    /**
     * Changes the place only.
     */
    OFF(EditorText.SYMMETRY_OFF, "symmetry-off", 1),
    /**
     * Mirrors the change across the vertical middle line.
     */
    LEFT_RIGHT(EditorText.SYMMETRY_LEFT_RIGHT, "symmetry-left-right", 2),
    /**
     * Mirrors the change across the horizontal middle line.
     */
    TOP_BOTTOM(EditorText.SYMMETRY_TOP_BOTTOM, "symmetry-top-bottom", 2),
    /**
     * Repeats the change turned half around the middle.
     */
    HALF_TURN(EditorText.SYMMETRY_HALF_TURN, "symmetry-half-turn", 2),
    /**
     * Repeats the change turned by each quarter around the middle; only for square maps.
     */
    QUARTER_TURN(EditorText.SYMMETRY_QUARTER_TURN, "symmetry-quarter-turn", 4);

    private final @NotNull EditorText text;
    private final @NotNull String icon;
    private final int imageCount;

    Symmetry(@NotNull EditorText text, @NotNull String icon, int imageCount) {
        this.text       = text;
        this.icon       = icon;
        this.imageCount = imageCount;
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


    /**
     * Returns the number of images of a place in a rectangle, the place itself included; a quarter turn of a rectangle that is not square has
     * none but the place.
     *
     * @param width  the width of the rectangle
     * @param height the height of the rectangle
     * @return the number of images
     */
    public int getImageCount(float width, float height) {
        return this == QUARTER_TURN && width != height ? 1 : this.imageCount;
    }

    /**
     * Finds an image of a point in a rectangle whose top left corner is at {@code 0, 0}; image {@code 0} is the point itself.
     *
     * @param image  the index of the image, below {@link #getImageCount}
     * @param x      the x of the point
     * @param y      the y of the point
     * @param width  the width of the rectangle
     * @param height the height of the rectangle
     * @return the x and the y of the image
     */
    public float @NotNull [] findImage(int image, float x, float y, float width, float height) {
        if (image == 0) {
            return new float[]{x, y};
        }

        return switch (this) {
            case OFF -> new float[]{x, y};
            case LEFT_RIGHT -> new float[]{width - x, y};
            case TOP_BOTTOM -> new float[]{x, height - y};
            case HALF_TURN -> new float[]{width - x, height - y};
            case QUARTER_TURN -> switch (image) {
                case 1 -> new float[]{width - y, x};
                case 2 -> new float[]{width - x, height - y};
                default -> new float[]{y, height - x};
            };
        };
    }

    /**
     * Finds an image of a cell in a grid: the cell under the image of the cell's centre.
     *
     * @param image   the index of the image, below {@link #getImageCount}
     * @param column  the column of the cell
     * @param row     the row of the cell
     * @param columns the columns of the grid
     * @param rows    the rows of the grid
     * @return the column and the row of the image
     */
    public int @NotNull [] findCellImage(int image, int column, int row, int columns, int rows) {
        float[] point = this.findImage(image, column + 0.5f, row + 0.5f, columns, rows);

        return new int[]{(int) Math.floor(point[0]), (int) Math.floor(point[1])};
    }
}
