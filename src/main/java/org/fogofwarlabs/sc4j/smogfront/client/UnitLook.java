package org.fogofwarlabs.sc4j.smogfront.client;

import org.fogofwarlabs.sc4j.engine.client.world.sprite.VisualSprite;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Holds how a building was drawn in a frame: its sprites with their frames and world points, the lowest first, such as the shadow of its
 * turret, its body and its turret.
 */
final class UnitLook {
    /**
     * Holds one drawn sprite of a building.
     */
    private static final class Part {
        private final @NotNull VisualSprite sprite;
        private final int frame;

        private final int x;
        private final int y;

        private Part(@NotNull VisualSprite sprite, int frame, int x, int y) {
            this.sprite = sprite;
            this.frame  = frame;

            this.x = x;
            this.y = y;
        }
    }


    private final @NotNull List<@NotNull Part> parts;

    /**
     * Creates a {@link UnitLook} instance.
     *
     * @param other the look whose parts the new one starts with, or {@code null} for none
     */
    UnitLook(@Nullable UnitLook other) {
        this.parts = other != null ? new ArrayList<>(other.parts) : new ArrayList<>();
    }

    /**
     * @return {@code true} if the look holds a drawn sprite, {@code false} otherwise
     */
    boolean isDrawn() {
        return !this.parts.isEmpty();
    }

    /**
     * @return the number of drawn sprites
     */
    int getPartCount() {
        return this.parts.size();
    }

    /**
     * Gets a drawn sprite.
     *
     * @param index the index of the sprite, the lowest first
     * @return the sprite
     */
    @NotNull VisualSprite getSprite(int index) {
        return this.parts.get(index).sprite;
    }

    /**
     * Gets the frame a sprite was drawn with.
     *
     * @param index the index of the sprite, the lowest first
     * @return the frame index in the sheet
     */
    int getFrame(int index) {
        return this.parts.get(index).frame;
    }

    /**
     * Gets the world x a sprite was drawn at.
     *
     * @param index the index of the sprite, the lowest first
     * @return the world x
     */
    int getX(int index) {
        return this.parts.get(index).x;
    }

    /**
     * Gets the world y a sprite was drawn at.
     *
     * @param index the index of the sprite, the lowest first
     * @return the world y
     */
    int getY(int index) {
        return this.parts.get(index).y;
    }


    /**
     * Adds a drawn sprite over the others.
     *
     * @param sprite the sprite
     * @param frame  the frame index in the sheet
     * @param x      the world x of its anchor
     * @param y      the world y of its anchor
     */
    void add(@NotNull VisualSprite sprite, int frame, int x, int y) {
        this.parts.add(new Part(sprite, frame, x, y));
    }

    /**
     * Drops every sprite.
     */
    void clear() {
        this.parts.clear();
    }
}
