package org.fogofwarlabs.sc4j.smogfront.client.hud;

import org.fogofwarlabs.sc4j.engine.client.camera.Camera;
import org.fogofwarlabs.sc4j.engine.client.input.InputEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Zooms the camera of a game between {@value #MINIMUM_ZOOM} and {@value #MAXIMUM_ZOOM} in steps of {@value #ZOOM_STEP}: the wheel zooms one
 * step per notch around the pointer, so that the world point under the pointer stays there, as far as the camera's bounds allow.
 * <p>
 * A game starts at the zoom of the window's height ({@link #findStartZoom}): 1.5 at 720 rows, 2 at 1080 and 2.5 at 1440.
 */
public final class ViewZoom {
    /**
     * The smallest zoom.
     */
    public static final float MINIMUM_ZOOM = 1;
    /**
     * The largest zoom.
     */
    public static final float MAXIMUM_ZOOM = 3;
    /**
     * The zoom one wheel step adds or takes.
     */
    public static final float ZOOM_STEP = 0.25f;

    private static final float START_ZOOM_BASE = 0.5f;
    private static final float START_ZOOM_HEIGHT = 720;

    /**
     * Finds the zoom a game starts at in a window: half a zoom plus one zoom per {@code 720} rows of the window, on a zoom step within the
     * zoom limits.
     *
     * @param height the logical height of the window
     * @return the zoom
     */
    public static float findStartZoom(int height) {
        return snap(START_ZOOM_BASE + height / START_ZOOM_HEIGHT);
    }

    private static float snap(float zoom) {
        return Math.clamp(Math.round(zoom / ZOOM_STEP) * ZOOM_STEP, MINIMUM_ZOOM, MAXIMUM_ZOOM);
    }


    private final @NotNull Camera camera;

    /**
     * Creates a {@link ViewZoom} instance and gives the camera its zoom limits.
     *
     * @param camera the camera
     */
    public ViewZoom(@NotNull Camera camera) {
        this.camera = camera;

        camera.setZoomLimits(MINIMUM_ZOOM, MAXIMUM_ZOOM);
    }

    /**
     * Sets the zoom a game starts at in a window ({@link #findStartZoom}).
     *
     * @param height the logical height of the window
     */
    public void start(int height) {
        this.camera.setZoom(findStartZoom(height));
    }

    /**
     * Zooms by steps and keeps the world point under a point of the screen there.
     *
     * @param steps the steps, positive to enlarge the world
     * @param x     the logical column of the point
     * @param y     the logical row of the point
     */
    public void zoomAt(int steps, float x, float y) {
        this.camera.setZoom(snap(this.camera.getZoom() + steps * ZOOM_STEP), x, y);
    }

    /**
     * Handles an input event: a wheel movement zooms a step for each notch around the pointer, away from the person to enlarge the world.
     *
     * @param event the event
     * @return {@code true} if the event was a wheel movement up or down, {@code false} otherwise
     */
    public boolean handleInput(@NotNull InputEvent event) {
        if (event.getType() != InputEvent.Type.WHEEL_SCROLLED || event.getVerticalOffset() == 0) {
            return false;
        }

        int notches = (int) Math.max(Math.round(Math.abs(event.getVerticalOffset())), 1);

        this.zoomAt(event.getVerticalOffset() > 0 ? notches : -notches, event.getX(), event.getY());

        return true;
    }
}
