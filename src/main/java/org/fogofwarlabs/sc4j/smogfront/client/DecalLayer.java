package org.fogofwarlabs.sc4j.smogfront.client;

import org.fogofwarlabs.sc4j.base.exception.IgnoreException;
import org.fogofwarlabs.sc4j.engine.client.camera.ViewTransform;
import org.fogofwarlabs.sc4j.engine.client.projection.WorldProjection;
import org.fogofwarlabs.sc4j.engine.client.render.Canvas;
import org.fogofwarlabs.sc4j.engine.client.render.Texture;
import org.fogofwarlabs.sc4j.engine.client.render.TextureSampling;
import org.fogofwarlabs.sc4j.engine.client.world.layer.WorldLayer;
import org.fogofwarlabs.sc4j.engine.resource.ResourceKey;
import org.fogofwarlabs.sc4j.engine.resource.ResourceProvider;
import org.fogofwarlabs.sc4j.engine.resource.ResourceTypes;
import org.fogofwarlabs.sc4j.engine.resource.graphics.Picture;
import org.fogofwarlabs.sc4j.smogfront.map.MapDecal;
import org.fogofwarlabs.sc4j.smogfront.map.MapDecals;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.*;

/**
 * Draws the decals of a map ({@link MapDecals}) flat on the ground in map order: each picture of the pack centred on its world position at its
 * scale. A picture is uploaded at its first draw and kept until the layer closes; a picture that cannot be read is skipped.
 */
public final class DecalLayer implements WorldLayer, AutoCloseable {
    private static final int OPAQUE_WHITE = 0xFFFFFFFF;
    private static final float PERCENT = 100;
    private static final float HALF = 0.5f;

    private static final int LEFT_X = 0;
    private static final int TOP_Y = 1;
    private static final int RIGHT_X = 4;
    private static final int BOTTOM_Y = 5;

    private final @NotNull Canvas canvas;
    private final @NotNull ResourceProvider resources;
    private final @NotNull List<@NotNull MapDecal> decals;

    private final @NotNull Map<@NotNull ResourceKey, @NotNull Picture> pictures;
    private final @NotNull Map<@NotNull ResourceKey, @NotNull Texture> textures;
    private final @NotNull Set<@NotNull ResourceKey> missing;
    private final float @NotNull [] corners;

    /**
     * Creates a {@link DecalLayer} instance.
     *
     * @param canvas    the canvas the layer draws on
     * @param resources the resources with the pictures
     * @param decals    the decals of the map, or {@code null} for a map without decals
     */
    public DecalLayer(@NotNull Canvas canvas, @NotNull ResourceProvider resources, @Nullable MapDecals decals) {
        this.canvas    = canvas;
        this.resources = resources;
        this.decals    = decals != null ? decals.getDecals() : List.of();

        this.pictures = new HashMap<>();
        this.textures = new HashMap<>();
        this.missing  = new HashSet<>();
        this.corners  = new float[WorldProjection.OUTLINE_LENGTH];
    }


    /**
     * Draws the layer for a frame: the decals of the map.
     *
     * @param viewport the frame's viewport
     */
    @Override
    public void draw(@NotNull ViewTransform viewport) {
        this.draw(viewport, this.decals, OPAQUE_WHITE);
    }

    /**
     * Draws decals.
     *
     * @param viewport the frame's viewport
     * @param decals   the decals in drawing order
     * @param color    the packed {@code 0xRRGGBBAA} colour the pictures are multiplied with
     */
    public void draw(@NotNull ViewTransform viewport, @NotNull List<@NotNull MapDecal> decals, int color) {
        for (MapDecal decal : decals) {
            Picture picture = this.findPicture(decal.getPicture());
            Texture texture = picture != null ? this.findTexture(decal.getPicture(), picture) : null;

            if (picture == null || texture == null) {
                continue;
            }

            float halfWidth = picture.getWidth() * decal.getScale() / PERCENT * HALF;
            float halfHeight = picture.getHeight() * decal.getScale() / PERCENT * HALF;

            viewport.outlineOnScreen(decal.getX() - halfWidth, decal.getY() - halfHeight, decal.getX() + halfWidth, decal.getY() + halfHeight,
                                     this.corners);

            float left = Math.min(this.corners[LEFT_X], this.corners[RIGHT_X]);
            float top = Math.min(this.corners[TOP_Y], this.corners[BOTTOM_Y]);
            float width = Math.abs(this.corners[RIGHT_X] - this.corners[LEFT_X]);
            float height = Math.abs(this.corners[BOTTOM_Y] - this.corners[TOP_Y]);

            if (left + width < 0 || top + height < 0 || left > viewport.getWidth() || top > viewport.getHeight()) {
                continue;
            }

            this.canvas.drawTexture(texture, left, top, width, height, color);
        }
    }

    /**
     * Finds the picture of a key, read at its first use.
     *
     * @param key the key of the picture
     * @return the picture, or {@code null} if it cannot be read
     */
    public @Nullable Picture findPicture(@NotNull ResourceKey key) {
        Picture picture = this.pictures.get(key);

        if (picture != null || this.missing.contains(key)) {
            return picture;
        }

        try {
            picture = this.resources.load(ResourceTypes.PICTURE, key);
        } catch (IOException | RuntimeException exception) {
            this.missing.add(key);

            return null;
        }

        this.pictures.put(key, picture);

        return picture;
    }

    private @Nullable Texture findTexture(@NotNull ResourceKey key, @NotNull Picture picture) {
        Texture texture = this.textures.get(key);

        if (texture != null) {
            return texture;
        }

        int[] colors = new int[picture.getWidth() * picture.getHeight()];

        picture.getColor().copyValues(0, 0, picture.getWidth(), picture.getHeight(), colors, 0);

        texture = this.canvas.uploadTexture(picture.getWidth(), picture.getHeight(), colors, TextureSampling.LINEAR);

        this.textures.put(key, texture);

        return texture;
    }


    /**
     * Disposes resources: releases the uploaded pictures.
     */
    @Override
    public void close() {
        for (Texture texture : this.textures.values()) {
            IgnoreException.execute(
                    texture::close
            );
        }

        this.textures.clear();
    }
}
