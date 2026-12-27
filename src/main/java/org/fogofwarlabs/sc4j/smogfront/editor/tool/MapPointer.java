package org.fogofwarlabs.sc4j.smogfront.editor.tool;

/**
 * Holds where the pointer stands over the map, in the world and on the map's area of the screen, the zoom of the view and the modifier keys
 * held.
 */
public final class MapPointer {
    private final float worldX;
    private final float worldY;

    private final float screenX;
    private final float screenY;
    private final float zoom;

    private final boolean shift;
    private final boolean control;

    /**
     * Creates a {@link MapPointer} instance.
     *
     * @param worldX  the world x
     * @param worldY  the world y
     * @param screenX the x on the map's area
     * @param screenY the y on the map's area
     * @param zoom    the zoom of the view, screen pixels per world unit
     * @param shift   whether a shift key is held
     * @param control whether a control key is held
     */
    public MapPointer(float worldX, float worldY, float screenX, float screenY, float zoom, boolean shift, boolean control) {
        this.worldX = worldX;
        this.worldY = worldY;

        this.screenX = screenX;
        this.screenY = screenY;
        this.zoom    = zoom;

        this.shift   = shift;
        this.control = control;
    }


    /**
     * @return the world x
     */
    public float getWorldX() {
        return this.worldX;
    }

    /**
     * @return the world y
     */
    public float getWorldY() {
        return this.worldY;
    }

    /**
     * @return the x on the map's area
     */
    public float getScreenX() {
        return this.screenX;
    }

    /**
     * @return the y on the map's area
     */
    public float getScreenY() {
        return this.screenY;
    }

    /**
     * @return the zoom of the view, screen pixels per world unit
     */
    public float getZoom() {
        return this.zoom;
    }

    /**
     * @return {@code true} if a shift key is held, {@code false} otherwise
     */
    public boolean isShiftDown() {
        return this.shift;
    }

    /**
     * @return {@code true} if a control key is held, {@code false} otherwise
     */
    public boolean isControlDown() {
        return this.control;
    }


    /**
     * Returns a distance on the screen in world units.
     *
     * @param pixels the distance in screen pixels
     * @return the distance in world units
     */
    public float toWorld(float pixels) {
        return pixels / this.zoom;
    }
}
