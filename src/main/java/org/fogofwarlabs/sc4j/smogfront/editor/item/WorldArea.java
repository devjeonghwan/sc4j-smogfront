package org.fogofwarlabs.sc4j.smogfront.editor.item;

import org.jetbrains.annotations.NotNull;

/**
 * Holds a rectangle of the world of a map, from its left and top edges to its right and bottom edges in world units.
 */
public final class WorldArea {
    private final float left;
    private final float top;
    private final float right;
    private final float bottom;

    /**
     * Creates a {@link WorldArea} instance between two corners in any order.
     *
     * @param firstX  the x of one corner
     * @param firstY  the y of one corner
     * @param secondX the x of the other corner
     * @param secondY the y of the other corner
     */
    public WorldArea(float firstX, float firstY, float secondX, float secondY) {
        this.left   = Math.min(firstX, secondX);
        this.top    = Math.min(firstY, secondY);
        this.right  = Math.max(firstX, secondX);
        this.bottom = Math.max(firstY, secondY);
    }


    /**
     * @return the left edge
     */
    public float getLeft() {
        return this.left;
    }

    /**
     * @return the top edge
     */
    public float getTop() {
        return this.top;
    }

    /**
     * @return the right edge
     */
    public float getRight() {
        return this.right;
    }

    /**
     * @return the bottom edge
     */
    public float getBottom() {
        return this.bottom;
    }

    /**
     * @return the width
     */
    public float getWidth() {
        return this.right - this.left;
    }

    /**
     * @return the height
     */
    public float getHeight() {
        return this.bottom - this.top;
    }


    /**
     * Tells whether a point lies in the rectangle, edges included.
     *
     * @param x the world x
     * @param y the world y
     * @return {@code true} if the point lies in it, {@code false} otherwise
     */
    public boolean contains(float x, float y) {
        return x >= this.left && x <= this.right && y >= this.top && y <= this.bottom;
    }

    /**
     * Tells whether another rectangle lies wholly in this one.
     *
     * @param other the other rectangle
     * @return {@code true} if it lies in this one, {@code false} otherwise
     */
    public boolean contains(@NotNull WorldArea other) {
        return other.left >= this.left && other.right <= this.right && other.top >= this.top && other.bottom <= this.bottom;
    }

    /**
     * Tells whether another rectangle shares a part with this one.
     *
     * @param other the other rectangle
     * @return {@code true} if they overlap, {@code false} otherwise
     */
    public boolean overlaps(@NotNull WorldArea other) {
        return other.left < this.right && other.right > this.left && other.top < this.bottom && other.bottom > this.top;
    }

    /**
     * Returns the rectangle grown by a margin on every side.
     *
     * @param margin the margin
     * @return the grown rectangle
     */
    public @NotNull WorldArea grow(float margin) {
        return new WorldArea(this.left - margin, this.top - margin, this.right + margin, this.bottom + margin);
    }
}
