package org.fogofwarlabs.sc4j.smogfront.client.ui;

import org.fogofwarlabs.sc4j.engine.client.ui.theme.Theme;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Holds the scale the menus are laid out at on a surface: {@code 1} on a surface of {@value #BASE_WIDTH} x {@value #BASE_HEIGHT} units or
 * less, growing with the surface in steps of {@value #STEP} up to {@value #MAXIMUM}. Every size of a menu is given at scale {@code 1} and
 * multiplied by the scale.
 */
public final class InterfaceScale {
    /**
     * The width of the surface the menus are designed for.
     */
    public static final int BASE_WIDTH = 1280;
    /**
     * The height of the surface the menus are designed for.
     */
    public static final int BASE_HEIGHT = 720;
    /**
     * The step of the scale.
     */
    public static final float STEP = 0.25f;
    /**
     * The largest scale.
     */
    public static final float MAXIMUM = 2;

    /**
     * The scale of the menus' own sizes.
     */
    public static final @NotNull InterfaceScale ONE = new InterfaceScale(1);

    /**
     * Returns the scale of a surface.
     *
     * @param width  the width of the surface
     * @param height the height of the surface
     * @return the scale
     */
    public static @NotNull InterfaceScale of(float width, float height) {
        float fit = Math.min(width / BASE_WIDTH, height / BASE_HEIGHT);
        float stepped = (float) Math.floor(fit / STEP) * STEP;

        return new InterfaceScale(Math.max(1, Math.min(MAXIMUM, stepped)));
    }

    /**
     * Returns the scale a theme of the menus lays out at.
     *
     * @param theme the theme
     * @return the scale of its {@link InterfaceThemeUtils#SCALE}
     */
    public static @NotNull InterfaceScale of(@NotNull Theme theme) {
        return new InterfaceScale(theme.getSize(InterfaceThemeUtils.SCALE));
    }


    private final float value;

    private InterfaceScale(float value) {
        this.value = value;
    }

    /**
     * @return the scale
     */
    public float getValue() {
        return this.value;
    }

    /**
     * Returns a size at this scale.
     *
     * @param size the size at scale {@code 1}
     * @return the scaled size
     */
    public float of(float size) {
        return size * this.value;
    }

    /**
     * Returns a whole size at this scale.
     *
     * @param size the size at scale {@code 1}
     * @return the scaled size, rounded
     */
    public int round(float size) {
        return Math.round(size * this.value);
    }

    /**
     * Indicates whether some other object is "equal to" this one.
     *
     * @param other the reference object with which to compare
     * @return {@code true} if this object is the same as the other argument, {@code false} otherwise
     * @implSpec Equal to a scale of the same value.
     */
    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof InterfaceScale scale && scale.value == this.value;
    }

    /**
     * Returns a hash code value for the object.
     *
     * @return a hash code value for this object
     * @implSpec Returns the hash code of the value.
     */
    @Override
    public int hashCode() {
        return Float.hashCode(this.value);
    }

    /**
     * @return the scale as a text, for diagnostics
     */
    @Override
    public @NotNull String toString() {
        return "x" + this.value;
    }
}
