package org.fogofwarlabs.sc4j.smogfront.computer.kit;

import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.jetbrains.annotations.NotNull;

/**
 * Describes how a faction gets a structure: a worker builds it on a site, or a producer makes a vehicle that drives to a site and turns into it.
 */
public final class Blueprint {
    private final @NotNull UnitType structure;
    private final @NotNull UnitType ordered;
    private final @NotNull UnitType source;

    private final int width;
    private final int height;

    private final int alloy;
    private final int condensate;

    /**
     * Creates a {@link Blueprint} instance.
     *
     * @param structure  the unit type of the structure as it stands
     * @param ordered    the unit type that is ordered: the structure for a worker, the vehicle for a producer
     * @param source     the unit type that takes the order: the worker or the producer
     * @param width      the width of the structure's footprint in world units
     * @param height     the height of the structure's footprint in world units
     * @param alloy      the alloy the order costs
     * @param condensate the condensate the order costs
     */
    public Blueprint(@NotNull UnitType structure, @NotNull UnitType ordered, @NotNull UnitType source,
                     int width, int height, int alloy, int condensate) {
        this.structure = structure;
        this.ordered   = ordered;
        this.source    = source;

        this.width  = width;
        this.height = height;

        this.alloy      = alloy;
        this.condensate = condensate;
    }

    /**
     * @return the unit type of the structure as it stands
     */
    public @NotNull UnitType getStructure() {
        return this.structure;
    }

    /**
     * @return the unit type that is ordered: the structure for a worker, the vehicle for a producer
     */
    public @NotNull UnitType getOrdered() {
        return this.ordered;
    }

    /**
     * @return the unit type that takes the order: the worker or the producer
     */
    public @NotNull UnitType getSource() {
        return this.source;
    }

    /**
     * @return {@code true} if a producer makes a vehicle for the site, {@code false} if a worker builds the structure
     */
    public boolean isVehicle() {
        return this.ordered != this.structure;
    }

    /**
     * @return the width of the structure's footprint in world units
     */
    public int getWidth() {
        return this.width;
    }

    /**
     * @return the height of the structure's footprint in world units
     */
    public int getHeight() {
        return this.height;
    }

    /**
     * @return the alloy the order costs
     */
    public int getAlloy() {
        return this.alloy;
    }

    /**
     * @return the condensate the order costs
     */
    public int getCondensate() {
        return this.condensate;
    }
}
