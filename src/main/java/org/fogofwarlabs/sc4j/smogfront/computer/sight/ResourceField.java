package org.fogofwarlabs.sc4j.smogfront.computer.sight;

import org.fogofwarlabs.sc4j.engine.entity.EntityRef;
import org.jetbrains.annotations.NotNull;

/**
 * Describes a group of resource containers of a map that one town hall serves, and the site of that town hall.
 */
public final class ResourceField {
    /**
     * The start slot of a field no player starts at.
     */
    public static final int NO_SLOT = -1;

    private final int x;
    private final int y;
    private final int startSlot;

    private final int @NotNull [] containerXs;
    private final int @NotNull [] containerYs;
    private final long @NotNull [] containers;

    private int hallX;
    private int hallY;
    private boolean hallSiteKnown;

    /**
     * Creates a {@link ResourceField} instance without town hall site.
     *
     * @param x           the x coordinate of the middle of the containers
     * @param y           the y coordinate of the middle of the containers
     * @param startSlot   the index of the player slot that starts at the field, or {@link #NO_SLOT}
     * @param containerXs the x coordinates of the places of the containers
     * @param containerYs the y coordinates of the places of the containers
     */
    public ResourceField(int x, int y, int startSlot, int @NotNull [] containerXs, int @NotNull [] containerYs) {
        this.x         = x;
        this.y         = y;
        this.startSlot = startSlot;

        this.containerXs = containerXs;
        this.containerYs = containerYs;
        this.containers  = new long[containerXs.length];

        this.hallX         = x;
        this.hallY         = y;
        this.hallSiteKnown = false;
    }

    /**
     * @return the x coordinate of the middle of the containers
     */
    public int getX() {
        return this.x;
    }

    /**
     * @return the y coordinate of the middle of the containers
     */
    public int getY() {
        return this.y;
    }

    /**
     * @return the index of the player slot that starts at the field, or {@link #NO_SLOT}
     */
    public int getStartSlot() {
        return this.startSlot;
    }

    /**
     * @return the number of containers the field had when the game began
     */
    public int getContainerCount() {
        return this.containers.length;
    }

    /**
     * Returns a container of the field.
     *
     * @param index the index of the container, {@code 0} up to {@link #getContainerCount()} exclusive
     * @return the encoded reference of the container, {@link EntityRef#NONE} for a container that is not bound to its unit
     */
    public long getContainer(int index) {
        return this.containers[index];
    }

    /**
     * @param index the index of the container, {@code 0} up to {@link #getContainerCount()} exclusive
     * @return the x coordinate of the place of the container
     */
    public int getContainerX(int index) {
        return this.containerXs[index];
    }

    /**
     * @param index the index of the container, {@code 0} up to {@link #getContainerCount()} exclusive
     * @return the y coordinate of the place of the container
     */
    public int getContainerY(int index) {
        return this.containerYs[index];
    }

    /**
     * @return the x coordinate of the middle of the town hall site, the middle of the containers while no site is known
     */
    public int getHallX() {
        return this.hallX;
    }

    /**
     * @return the y coordinate of the middle of the town hall site, the middle of the containers while no site is known
     */
    public int getHallY() {
        return this.hallY;
    }

    /**
     * @return {@code true} if the town hall site is known, {@code false} otherwise
     */
    public boolean isHallSiteKnown() {
        return this.hallSiteKnown;
    }

    /**
     * Sets the town hall site.
     *
     * @param x the x coordinate of the middle of the site
     * @param y the y coordinate of the middle of the site
     */
    public void setHallSite(int x, int y) {
        this.hallX         = x;
        this.hallY         = y;
        this.hallSiteKnown = true;
    }


    /**
     * Binds a container to its unit.
     *
     * @param index     the index of the container, {@code 0} up to {@link #getContainerCount()} exclusive
     * @param reference the encoded reference of the unit
     */
    public void bindContainer(int index, long reference) {
        this.containers[index] = reference;
    }
}
