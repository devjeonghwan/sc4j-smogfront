package org.fogofwarlabs.sc4j.smogfront.computer.economy;

import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.math.IntegerMathUtils;
import org.fogofwarlabs.sc4j.engine.math.MutablePoint;
import org.fogofwarlabs.sc4j.engine.state.StateHash;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotReader;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotWriter;
import org.fogofwarlabs.sc4j.smogfront.computer.ComputerWorld;
import org.fogofwarlabs.sc4j.smogfront.computer.kit.Blueprint;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * Orders the structures the parts of a computer player want: finds the worker or producer that takes the order, saves the resources while
 * the player cannot pay, finds the site and gives the order. After an order the parts wait a short time, so that the census of the next
 * decision counts the ordered structure.
 */
public final class SiteOrders {
    /**
     * The number of ticks the parts wait after an order.
     */
    private static final int ORDER_PAUSE = 30;
    /**
     * The number of places at which a site is looked for: the anchor, then places farther toward the enemy, where a base that is full has
     * ground left.
     */
    private static final int OUTWARD_STEPS = 3;
    /**
     * The distance between two such places, in world units.
     */
    private static final int OUTWARD_REACH = 480;

    private final @NotNull SitePlanner planner;
    private final @NotNull MutablePoint site;

    private int nextOrderTick;

    /**
     * Creates a {@link SiteOrders} instance.
     */
    public SiteOrders() {
        this.planner = new SitePlanner();
        this.site    = new MutablePoint();

        this.nextOrderTick = 0;
    }

    /**
     * @return the planner of the sites
     */
    public @NotNull SitePlanner getPlanner() {
        return this.planner;
    }

    /**
     * Checks whether the parts wait after an order.
     *
     * @param world the world of the player
     * @return {@code true} if no order is given at this decision, {@code false} otherwise
     */
    public boolean isPaused(@NotNull ComputerWorld world) {
        return world.getTick() < this.nextOrderTick;
    }


    /**
     * Returns the x coordinate of the place a distance from an anchor toward the enemy.
     *
     * @param world   the world of the player
     * @param anchorX the x coordinate of the anchor
     * @param anchorY the y coordinate of the anchor
     * @param reach   the distance in world units, negative for a place away from the enemy
     * @return the x coordinate
     */
    public int getFrontX(@NotNull ComputerWorld world, int anchorX, int anchorY, int reach) {
        int distance = Math.max(1, IntegerMathUtils.getDistance(anchorX, anchorY, world.getEnemyX(), world.getEnemyY()));

        return anchorX + (world.getEnemyX() - anchorX) * reach / distance;
    }

    /**
     * Returns the y coordinate of the place a distance from an anchor toward the enemy.
     *
     * @param world   the world of the player
     * @param anchorX the x coordinate of the anchor
     * @param anchorY the y coordinate of the anchor
     * @param reach   the distance in world units, negative for a place away from the enemy
     * @return the y coordinate
     */
    public int getFrontY(@NotNull ComputerWorld world, int anchorX, int anchorY, int reach) {
        int distance = Math.max(1, IntegerMathUtils.getDistance(anchorX, anchorY, world.getEnemyX(), world.getEnemyY()));

        return anchorY + (world.getEnemyY() - anchorY) * reach / distance;
    }

    /**
     * Pursues a structure around an anchor: orders it on the open site nearest to a focus, or saves its cost while the player cannot pay it.
     * When the ground around the anchor has no site, the anchor and the focus move toward the enemy, {@value #OUTWARD_REACH} world units at
     * a time. Nothing happens while no builder can take the order, or while the player lacks condensate the structure costs.
     *
     * @param world     the world of the player
     * @param blueprint the blueprint
     * @param anchorX   the x coordinate of the anchor, such as a town hall
     * @param anchorY   the y coordinate of the anchor
     * @param focusX    the x coordinate of the focus
     * @param focusY    the y coordinate of the focus
     * @return {@code true} if the structure was ordered or its cost was saved, {@code false} otherwise
     */
    public boolean pursue(@NotNull ComputerWorld world, @NotNull Blueprint blueprint, int anchorX, int anchorY, int focusX, int focusY) {
        Unit builder = this.findReadyBuilder(world, blueprint, anchorX, anchorY);

        if (builder == null) {
            return false;
        }

        if (!world.canAfford(blueprint.getAlloy(), blueprint.getCondensate())) {
            world.reserve(blueprint.getAlloy(), blueprint.getCondensate());

            return true;
        }

        for (int step = 0; step < OUTWARD_STEPS; step++) {
            int shiftX = this.getFrontX(world, anchorX, anchorY, step * OUTWARD_REACH) - anchorX;
            int shiftY = this.getFrontY(world, anchorX, anchorY, step * OUTWARD_REACH) - anchorY;

            if (this.planner.findSite(world, blueprint, builder, anchorX + shiftX, anchorY + shiftY, focusX + shiftX, focusY + shiftY,
                                      world.getKit().getLaneWidth(), this.site)) {
                return this.place(world, blueprint, builder, this.site.getX(), this.site.getY());
            }
        }

        this.nextOrderTick = world.getTick() + ORDER_PAUSE;

        return false;
    }

    /**
     * Finds the builder for a structure the player could pay but for alloy.
     *
     * @param world     the world of the player
     * @param blueprint the blueprint
     * @param x         the x coordinate of the place the builder is wanted at
     * @param y         the y coordinate of the place the builder is wanted at
     * @return the worker or the producer, or {@code null} while none can take the order or the player lacks condensate the structure costs
     */
    public @Nullable Unit findReadyBuilder(@NotNull ComputerWorld world, @NotNull Blueprint blueprint, int x, int y) {
        Unit builder = world.findBuilder(blueprint, x, y);

        if (builder == null || !world.isOpen(blueprint, builder) || blueprint.getCondensate() > Math.max(0, world.getCondensate())) {
            return null;
        }

        return builder;
    }

    /**
     * Orders a structure on a site and starts the wait after an order.
     *
     * @param world     the world of the player
     * @param blueprint the blueprint
     * @param builder   the worker or the producer
     * @param x         the x coordinate of the middle of the site
     * @param y         the y coordinate of the middle of the site
     * @return {@code true} if the order was given, {@code false} if it was refused
     */
    public boolean place(@NotNull ComputerWorld world, @NotNull Blueprint blueprint, @NotNull Unit builder, int x, int y) {
        if (!world.place(blueprint, builder, x, y)) {
            return false;
        }

        this.nextOrderTick = world.getTick() + ORDER_PAUSE;

        return true;
    }


    /**
     * Mixes the tick of the next order into the hash.
     *
     * @param hash the hash being computed
     */
    public void contributeStateHash(@NotNull StateHash hash) {
        hash.mix(this.nextOrderTick);
    }

    /**
     * Writes the tick of the next order.
     *
     * @param writer the writer of the snapshot
     */
    public void writeSnapshot(@NotNull StateSnapshotWriter writer) {
        writer.writeInt(this.nextOrderTick);
    }

    /**
     * Reads the tick of the next order back.
     *
     * @param reader the reader of the snapshot
     * @throws IOException if the snapshot ends early
     */
    public void readSnapshot(@NotNull StateSnapshotReader reader) throws IOException {
        this.nextOrderTick = reader.readInt();
    }
}
