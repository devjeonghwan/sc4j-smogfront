package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.display.DetailSet;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.render.PictureRenderer;
import org.fogofwarlabs.sc4j.engine.client.render.Texture;
import org.fogofwarlabs.sc4j.engine.client.ui.theme.BoxStyle;
import org.fogofwarlabs.sc4j.engine.resource.graphics.Picture;
import org.jetbrains.annotations.NotNull;

/**
 * Draws a picture sliced by its borders (nine-slice) into a box with the borders at a scale: the corners keep their scaled size, the edges and
 * the centre stretch or repeat ({@link SliceFill}). The pieces come from the detail picture of the drawn size and sample linearly.
 */
public final class SlicedBox implements BoxStyle {
    private static final int PIECES = 3;
    private static final int MIDDLE = 1;

    /**
     * Draws a picture sliced by its borders into a box, its edges and its centre stretched.
     *
     * @param pictures the renderer of the picture
     * @param canvas   the canvas of the renderer
     * @param details  the picture with its borders and its details
     * @param x        the left edge of the box
     * @param y        the top edge of the box
     * @param width    the width of the box
     * @param height   the height of the box
     * @param scale    the scale of the borders
     * @param color    the packed colour multiplied with the picture
     */
    public static void draw(@NotNull PictureRenderer pictures, @NotNull Canvas canvas, @NotNull DetailSet<Picture> details,
                            float x, float y, float width, float height, float scale, int color) {
        draw(pictures, canvas, details, SliceFill.STRETCH, x, y, width, height, scale, color);
    }

    /**
     * Draws a picture sliced by its borders into a box.
     *
     * @param pictures the renderer of the picture
     * @param canvas   the canvas of the renderer
     * @param details  the picture with its borders and its details
     * @param fill     how the edges and the centre fill the box
     * @param x        the left edge of the box
     * @param y        the top edge of the box
     * @param width    the width of the box
     * @param height   the height of the box
     * @param scale    the scale of the borders and of repeated pieces
     * @param color    the packed colour multiplied with the picture
     */
    public static void draw(@NotNull PictureRenderer pictures, @NotNull Canvas canvas, @NotNull DetailSet<Picture> details,
                            @NotNull SliceFill fill, float x, float y, float width, float height, float scale, int color) {
        if (width <= 0 || height <= 0) {
            return;
        }

        Picture picture = details.getResource();
        Picture drawn = details.find(canvas.getPixelScaleX() * scale);
        Texture texture = pictures.getTexture(drawn, PictureRenderer.NO_TEAM_COLOR);
        float horizontal = (picture.getBorderLeft() + picture.getBorderRight()) * scale;
        float vertical = (picture.getBorderTop() + picture.getBorderBottom()) * scale;
        float shrinkX = horizontal > width ? width / horizontal : 1;
        float shrinkY = vertical > height ? height / vertical : 1;
        float[] columns = {x, x + picture.getBorderLeft() * scale * shrinkX, x + width - picture.getBorderRight() * scale * shrinkX, x + width};
        float[] rows = {y, y + picture.getBorderTop() * scale * shrinkY, y + height - picture.getBorderBottom() * scale * shrinkY, y + height};
        float[] textureColumns = {0, (float) drawn.getBorderLeft() / drawn.getWidth(), 1 - (float) drawn.getBorderRight() / drawn.getWidth(), 1};
        float[] textureRows = {0, (float) drawn.getBorderTop() / drawn.getHeight(), 1 - (float) drawn.getBorderBottom() / drawn.getHeight(), 1};
        float tileWidth = (picture.getWidth() - picture.getBorderLeft() - picture.getBorderRight()) * scale;
        float tileHeight = (picture.getHeight() - picture.getBorderTop() - picture.getBorderBottom()) * scale;

        for (int row = 0; row < PIECES; row++) {
            for (int column = 0; column < PIECES; column++) {
                float pieceWidth = columns[column + 1] - columns[column];
                float pieceHeight = rows[row + 1] - rows[row];

                if (pieceWidth > 0 && pieceHeight > 0) {
                    drawPiece(canvas, texture, columns[column], rows[row], pieceWidth, pieceHeight,
                              fill == SliceFill.REPEAT && column == MIDDLE && tileWidth > 0 ? tileWidth : pieceWidth,
                              fill == SliceFill.REPEAT && row == MIDDLE && tileHeight > 0 ? tileHeight : pieceHeight,
                              textureColumns[column], textureRows[row], textureColumns[column + 1], textureRows[row + 1], color);
                }
            }
        }
    }

    /**
     * Fills a piece of the box with tiles of a part of the texture, the last tile of a row or column cut off where the piece ends.
     */
    private static void drawPiece(@NotNull Canvas canvas, @NotNull Texture texture, float x, float y, float width, float height,
                                  float tileWidth, float tileHeight, float u0, float v0, float u1, float v1, int color) {
        for (int row = 0; row * tileHeight < height; row++) {
            float top = row * tileHeight;
            float shownHeight = Math.min(tileHeight, height - top);

            for (int column = 0; column * tileWidth < width; column++) {
                float left = column * tileWidth;
                float shownWidth = Math.min(tileWidth, width - left);

                canvas.drawTexture(texture, x + left, y + top, shownWidth, shownHeight,
                                   u0, v0, u0 + (u1 - u0) * shownWidth / tileWidth, v0 + (v1 - v0) * shownHeight / tileHeight, color);
            }
        }
    }


    private final @NotNull PictureRenderer pictures;
    private final @NotNull DetailSet<Picture> details;
    private final @NotNull SliceFill fill;
    private final float scale;
    private final int color;

    /**
     * Creates a {@link SlicedBox} instance whose edges and centre stretch.
     *
     * @param pictures the renderer of the picture
     * @param details  the picture with its borders and its details
     * @param scale    the scale of the borders
     * @param color    the packed colour multiplied with the picture
     */
    public SlicedBox(@NotNull PictureRenderer pictures, @NotNull DetailSet<Picture> details, float scale, int color) {
        this(pictures, details, SliceFill.STRETCH, scale, color);
    }

    /**
     * Creates a {@link SlicedBox} instance.
     *
     * @param pictures the renderer of the picture
     * @param details  the picture with its borders and its details
     * @param fill     how the edges and the centre fill the box
     * @param scale    the scale of the borders and of repeated pieces
     * @param color    the packed colour multiplied with the picture
     */
    public SlicedBox(@NotNull PictureRenderer pictures, @NotNull DetailSet<Picture> details, @NotNull SliceFill fill, float scale, int color) {
        this.pictures = pictures;
        this.details  = details;
        this.fill     = fill;
        this.scale    = scale;
        this.color    = color;
    }

    /**
     * Draws the box.
     *
     * @param canvas the canvas, between its begin and end
     * @param x      the left coordinate
     * @param y      the top coordinate
     * @param width  the width
     * @param height the height
     */
    @Override
    public void draw(@NotNull Canvas canvas, float x, float y, float width, float height) {
        draw(this.pictures, canvas, this.details, this.fill, x, y, width, height, this.scale, this.color);
    }
}
