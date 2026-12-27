package org.fogofwarlabs.sc4j.smogfront.mode;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.action.ActionVerdict;
import org.fogofwarlabs.sc4j.engine.column.ColumnKey;
import org.fogofwarlabs.sc4j.engine.column.ColumnReset;
import org.fogofwarlabs.sc4j.engine.column.IntColumn;
import org.fogofwarlabs.sc4j.engine.content.definition.UnitProperties;
import org.fogofwarlabs.sc4j.engine.content.table.TypeTable;
import org.fogofwarlabs.sc4j.engine.content.type.OrderType;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.content.value.CollisionShape;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.entity.pool.EntityPool;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.game.system.ColumnRegistrar;
import org.fogofwarlabs.sc4j.engine.game.system.GameSystem;
import org.fogofwarlabs.sc4j.engine.game.system.SystemKey;
import org.fogofwarlabs.sc4j.engine.map.grid.GridTopology;
import org.fogofwarlabs.sc4j.engine.math.MutablePoint;
import org.fogofwarlabs.sc4j.engine.order.OrderTarget;
import org.fogofwarlabs.sc4j.engine.production.*;
import org.fogofwarlabs.sc4j.smogfront.rules.SmogfrontPlacementRules;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Keeps the sites of the units that are made to turn into a structure somewhere else: a producer is ordered to make a unit for a site
 * ({@link SiteBuildBehavior}), and the unit drives to the site when it is made and turns into its structure there
 * ({@link SiteDeployBehavior}).
 * <p>
 * A site is the middle of the footprint the structure takes; the entry of a producer's queue has it as its target ({@link QueueEntry#getTarget}).
 * The system keeps, in columns of the unit pool,
 * <ul>
 *     <li>the site of the entry whose unit a producer made last, until the unit is sent off ({@link #takeFinishedSite});</li>
 *     <li>why a unit gave up its site or a producer refused one ({@link #getRefusal}), for the HUD.</li>
 * </ul>
 * <p>
 * Determinism contract: the system draws no random value and searches sites in a fixed order.
 */
public final class DeploySites implements GameSystem {
    /**
     * The key of the deploy sites of a game.
     */
    public static final @NotNull SystemKey<DeploySites> KEY = SystemKey.of("smogfront.deploy-sites", DeploySites.class);

    /**
     * The largest distance in cells of the site grid between a site that is not free and the free site a unit takes in its place.
     */
    public static final int SEARCH_CELLS = 3;

    /**
     * The refusal of a unit that gave up no site.
     */
    public static final int NO_REFUSAL = 0;
    /**
     * The refusal of a site that is not free and has no free site near it.
     */
    public static final int SITE_TAKEN = 1;
    /**
     * The refusal of a site the rules of the structure do not allow, with no allowed site near it.
     */
    public static final int SITE_REFUSED = 2;
    /**
     * The refusal of a site the unit found no way to.
     */
    public static final int NO_WAY = 3;
    /**
     * The refusal of a drop-off site too near a resource container ({@link SmogfrontPlacementRules#NEAR_RESOURCES}), with no allowed site near
     * it.
     */
    public static final int NEAR_RESOURCES = 4;

    private static final int HALF = 2;

    private static final int SITE_VALUES = 3;
    private static final int SET_VALUE = 0;
    private static final int X_VALUE = 1;
    private static final int Y_VALUE = 2;

    private static final @NotNull ColumnKey<IntColumn> FINISHED_SITE = ColumnKey.ofInts("smogfront.sites.finished", SITE_VALUES, 0,
                                                                                        ColumnReset.ON_ALLOCATE);
    private static final @NotNull ColumnKey<IntColumn> REFUSAL = ColumnKey.ofInt("smogfront.sites.refusal", NO_REFUSAL, ColumnReset.ON_ALLOCATE);

    private static <T> @NotNull T requireAttached(@Nullable T value) {
        if (value == null) {
            throw Exceptions.newIllegalStateException("The deploy sites are not attached.");
        }

        return value;
    }

    /**
     * Returns the cell edge nearest to a coordinate, the higher of two equally near ones.
     */
    private static int snap(int edge, int cellSize) {
        return Math.floorDiv(edge + cellSize / HALF, cellSize) * cellSize;
    }


    private final @NotNull OrderType vehicleOrder;
    private final @NotNull OrderType deployOrder;

    private final @NotNull MutablePoint scratchPoint;

    private @Nullable Game game;

    private @Nullable TypeTable<UnitType> unitTable;

    private @Nullable IntColumn finishedSites;
    private @Nullable IntColumn refusals;

    /**
     * Creates a {@link DeploySites} instance.
     *
     * @param vehicleOrder the order of a unit that makes a building vehicle for a site
     * @param deployOrder  the order of a building vehicle that drives to a site and turns into its structure there
     */
    public DeploySites(@NotNull OrderType vehicleOrder, @NotNull OrderType deployOrder) {
        this.vehicleOrder = vehicleOrder;
        this.deployOrder  = deployOrder;

        this.scratchPoint = new MutablePoint();

        this.game = null;

        this.unitTable = null;

        this.finishedSites = null;
        this.refusals      = null;
    }

    /**
     * Declares the columns this system keeps per entity; the game creates them in its pools after the columns of the game definition, in system
     * registration order. Called once per game, after every system is created and before the pools exist.
     * <p>
     * Declares the site of the last made unit and the refusal of each unit.
     *
     * @param registrar receives the columns
     */
    @Override
    public void declareColumns(@NotNull ColumnRegistrar registrar) {
        registrar.addColumn(Unit.KIND, FINISHED_SITE);
        registrar.addColumn(Unit.KIND, REFUSAL);
    }

    /**
     * Resolves what this system uses from the game. Called once, after every system exists.
     *
     * @param game the game
     */
    @Override
    public void attach(@NotNull Game game) {
        EntityPool<Unit> pool = game.getPool(Unit.KIND);

        this.game = game;

        this.unitTable = game.getContent().getTable(UnitType.KIND);

        this.finishedSites = pool.getColumn(FINISHED_SITE);
        this.refusals      = pool.getColumn(REFUSAL);

        game.getEvents().addListener(QueueEntryClearedEvent.TYPE, this::onQueueEntryCleared);
    }

    /**
     * @return the order of a unit that makes a building vehicle for a site
     */
    public @NotNull OrderType getVehicleOrder() {
        return this.vehicleOrder;
    }

    /**
     * @return the order of a building vehicle that drives to a site and turns into its structure there
     */
    public @NotNull OrderType getDeployOrder() {
        return this.deployOrder;
    }


    /**
     * Finds the site of an entry of a producer's queue.
     *
     * @param producer the producing unit
     * @param slot     the queue slot
     * @param site     receives the middle of the site
     * @return {@code true} if the entry has a site and it was written, {@code false} otherwise
     * @throws IllegalStateException if the system is not attached
     */
    public boolean findQueuedSite(@NotNull Unit producer, int slot, @NotNull MutablePoint site) {
        List<QueueEntry> entries = requireAttached(this.game).getSystem(ProductionSystem.KEY).getQueueEntries(producer);

        if (slot < 0 || slot >= entries.size()) {
            return false;
        }

        OrderTarget target = entries.get(slot).getTarget();

        if (!target.hasPoint()) {
            return false;
        }

        site.set(target.getX(), target.getY());

        return true;
    }

    /**
     * Takes the site of the entry whose unit a producer made last away from the producer.
     *
     * @param producer the producing unit
     * @param site     receives the middle of the site
     * @return {@code true} if the entry had a site and it was written, {@code false} otherwise
     * @throws IllegalStateException if the system is not attached
     */
    public boolean takeFinishedSite(@NotNull Unit producer, @NotNull MutablePoint site) {
        IntColumn sites = requireAttached(this.finishedSites);
        int index = producer.getIndex();
        boolean set = sites.get(index, SET_VALUE) != 0;

        if (set) {
            site.set(sites.get(index, X_VALUE), sites.get(index, Y_VALUE));
        }

        sites.set(index, SET_VALUE, 0);
        sites.set(index, X_VALUE, 0);
        sites.set(index, Y_VALUE, 0);

        return set;
    }

    /**
     * Returns why a unit gave up the site it was sent to, or why a producer refused the site of the last unit it was ordered to make.
     *
     * @param unit the unit
     * @return {@link #NO_REFUSAL}, {@link #SITE_TAKEN}, {@link #SITE_REFUSED}, {@link #NO_WAY} or {@link #NEAR_RESOURCES}
     * @throws IllegalStateException if the system is not attached
     */
    public int getRefusal(@NotNull Unit unit) {
        return requireAttached(this.refusals).get(unit.getIndex());
    }

    /**
     * Sets why a unit gave up its site or refused one.
     *
     * @param unit    the unit
     * @param refusal {@link #NO_REFUSAL}, {@link #SITE_TAKEN}, {@link #SITE_REFUSED}, {@link #NO_WAY} or {@link #NEAR_RESOURCES}
     * @throws IllegalStateException if the system is not attached
     */
    public void setRefusal(@NotNull Unit unit, int refusal) {
        requireAttached(this.refusals).set(unit.getIndex(), refusal);
    }

    /**
     * Sets the refusal of a unit from the verdict that refused its site: {@link #NEAR_RESOURCES} for a drop-off site too near a resource
     * container, {@link #SITE_TAKEN} for another site the placement refused, else {@link #SITE_REFUSED}.
     *
     * @param unit    the unit
     * @param verdict the refused verdict
     * @throws IllegalStateException if the system is not attached
     */
    public void setRefusal(@NotNull Unit unit, @NotNull ActionVerdict verdict) {
        if (verdict == SmogfrontPlacementRules.NEAR_RESOURCES) {
            this.setRefusal(unit, NEAR_RESOURCES);
        } else {
            this.setRefusal(unit, verdict.getReason() == ActionVerdict.Reason.INVALID_SITE ? SITE_TAKEN : SITE_REFUSED);
        }
    }

    /**
     * Finds the center of the site a structure takes around a position: the center of its footprint with the left and top edge of its collision
     * box at the cell edges of the site grid nearest to their place around the position.
     *
     * @param structure the unit type of the structure
     * @param x         the x coordinate of the position
     * @param y         the y coordinate of the position
     * @param center    receives the center of the site
     * @throws IllegalStateException if the system is not attached
     */
    public void findSiteCenter(@NotNull UnitType structure, int x, int y, @NotNull MutablePoint center) {
        PlacementRules rules = this.getPlacementRules();
        CollisionShape shape = requireAttached(this.unitTable).get(UnitProperties.COLLISION, structure);

        this.snapSite(structure, x - shape.getLeft() - 1 + rules.getFootprintWidth(structure) / HALF,
                      y - shape.getUp() - 1 + rules.getFootprintHeight(structure) / HALF, center);
    }

    /**
     * Finds the position of a structure on a site: moves the center of the site onto the site grid and finds the position there
     * ({@link #findPositionOnSite}).
     *
     * @param structure the unit type of the structure
     * @param x         the x coordinate of the center of the site
     * @param y         the y coordinate of the center of the site
     * @param position  receives the position
     * @throws IllegalStateException if the system is not attached
     */
    public void findUnitPosition(@NotNull UnitType structure, int x, int y, @NotNull MutablePoint position) {
        this.snapSite(structure, x, y, position);
        this.findPositionOnSite(structure, position.getX(), position.getY(), position);
    }

    /**
     * Finds the position of a structure on a site whose center lies on the site grid: the position at which the left and top edge of its
     * collision box lie one unit within the footprint around the center.
     *
     * @param structure the unit type of the structure
     * @param x         the x coordinate of the center of the site
     * @param y         the y coordinate of the center of the site
     * @param position  receives the position
     * @throws IllegalStateException if the system is not attached
     */
    public void findPositionOnSite(@NotNull UnitType structure, int x, int y, @NotNull MutablePoint position) {
        PlacementRules rules = this.getPlacementRules();
        CollisionShape shape = requireAttached(this.unitTable).get(UnitProperties.COLLISION, structure);

        position.set(x - rules.getFootprintWidth(structure) / HALF + shape.getLeft() + 1,
                     y - rules.getFootprintHeight(structure) / HALF + shape.getUp() + 1);
    }

    /**
     * Moves the center of a site so that the edges of the footprint of the structure lie on the nearest cell edges of the site grid.
     */
    private void snapSite(@NotNull UnitType structure, int x, int y, @NotNull MutablePoint center) {
        PlacementRules rules = this.getPlacementRules();
        GridTopology grid = rules.findSiteGrid();
        int halfWidth = rules.getFootprintWidth(structure) / HALF;
        int halfHeight = rules.getFootprintHeight(structure) / HALF;

        if (grid == null) {
            center.set(x, y);
        } else {
            center.set(snap(x - halfWidth, grid.getCellWidth()) + halfWidth, snap(y - halfHeight, grid.getCellHeight()) + halfHeight);
        }
    }

    private @NotNull PlacementRules getPlacementRules() {
        return requireAttached(this.game).getSystem(ConstructionSystem.KEY).getPlacementRules();
    }

    /**
     * Checks whether a unit of a type may turn into its structure on a site: the unit type turns into a structure, and the placement rules
     * take the structure on the cells nearest to the site ({@link PlacementRules#checkSite}). A unit type that turns into no structure is
     * refused with {@link ActionVerdict#UNSUPPORTED}.
     *
     * @param unit the unit that asks: the unit that would turn into the structure, or the producer that is ordered to make it
     * @param type the unit type that would turn into the structure
     * @param x    the x coordinate of the middle of the site
     * @param y    the y coordinate of the middle of the site
     * @return {@link ActionVerdict#ALLOWED} if the site takes the structure, else why not
     * @throws IllegalStateException if the system is not attached
     */
    public @NotNull ActionVerdict checkSite(@NotNull Unit unit, @NotNull UnitType type, int x, int y) {
        UnitType structure = ModeUtils.findSiteStructure(requireAttached(this.game), type);

        if (structure == null) {
            return ActionVerdict.UNSUPPORTED;
        }

        this.snapSite(structure, x, y, this.scratchPoint);

        return this.getPlacementRules().checkSite(unit, structure, this.scratchPoint.getX(), this.scratchPoint.getY(), null);
    }

    /**
     * Finds the site a unit of a type takes for a wanted site: the wanted site if it takes the structure ({@link #checkSite}), else the
     * nearest site that does among those whose middle lies at most {@value #SEARCH_CELLS} cells of the site grid from the wanted one.
     *
     * @param unit the unit that asks
     * @param type the unit type that would turn into the structure
     * @param x    the x coordinate of the middle of the wanted site
     * @param y    the y coordinate of the middle of the wanted site
     * @param site receives the middle of the found site
     * @return {@link ActionVerdict#ALLOWED} if a site was found and written, else the verdict of the wanted site
     * @throws IllegalStateException if the system is not attached
     */
    public @NotNull ActionVerdict findFreeSite(@NotNull Unit unit, @NotNull UnitType type, int x, int y, @NotNull MutablePoint site) {
        ActionVerdict wanted = this.checkSite(unit, type, x, y);
        GridTopology grid = this.getPlacementRules().findSiteGrid();
        long nearest = Long.MAX_VALUE;

        if (wanted.isAllowed()) {
            site.set(x, y);

            return wanted;
        }

        if (grid == null) {
            return wanted;
        }

        for (int row = -SEARCH_CELLS; row <= SEARCH_CELLS; row++) {
            for (int column = -SEARCH_CELLS; column <= SEARCH_CELLS; column++) {
                int siteX = x + column * grid.getCellWidth();
                int siteY = y + row * grid.getCellHeight();
                long distance = (long) column * column + (long) row * row;

                if (distance < nearest && this.checkSite(unit, type, siteX, siteY).isAllowed()) {
                    nearest = distance;
                    site.set(siteX, siteY);
                }
            }
        }

        return nearest != Long.MAX_VALUE ? ActionVerdict.ALLOWED : wanted;
    }

    /**
     * Keeps the site of an entry whose unit was made as the site of the unit the producer made last.
     */
    private void onQueueEntryCleared(@NotNull QueueEntryClearedEvent event) {
        Unit producer = event.getProducer();

        if (event.getCause() != ClearCause.PRODUCED) {
            return;
        }

        IntColumn sites = requireAttached(this.finishedSites);
        int index = producer.getIndex();
        boolean set = this.findQueuedSite(producer, event.getSlot(), this.scratchPoint);

        sites.set(index, SET_VALUE, set ? 1 : 0);
        sites.set(index, X_VALUE, set ? this.scratchPoint.getX() : 0);
        sites.set(index, Y_VALUE, set ? this.scratchPoint.getY() : 0);
    }
}
