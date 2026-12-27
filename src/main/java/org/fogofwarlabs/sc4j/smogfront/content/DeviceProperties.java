package org.fogofwarlabs.sc4j.smogfront.content;

import org.fogofwarlabs.sc4j.engine.content.property.*;
import org.fogofwarlabs.sc4j.engine.content.type.Faction;
import org.fogofwarlabs.sc4j.engine.content.type.ResourceKind;
import org.fogofwarlabs.sc4j.engine.content.type.UnitTag;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Declares the properties the game adds to the unit types ({@link UnitType#KIND}) for the map devices and the smog: what makes, clears and
 * sees through smog, which unit types stand on a device or capture one, what they earn, and how a device is shut down and started again;
 * and the properties the game adds to the factions ({@link Faction#KIND}) for the sight of their units in smog ({@link #SMOG_SIGHT_SHARE})
 * and for how thick their players see the smog drawn ({@link #SMOG_HAZE}).
 * <p>
 * A device is a unit of the map that a unit of a player holds: a building that stands on it ({@link #SITE}) or a building that captures it
 * from beside it ({@link #CAPTURE}). Distances are world units, times are ticks.
 */
public final class DeviceProperties {
    /**
     * The opacity of the drawn smog for a viewer without a faction and a faction without {@link #SMOG_HAZE}, in percent of the full haze.
     */
    public static final int DEFAULT_SMOG_HAZE = 55;
    /**
     * The share of its sight range a unit keeps in smog without {@link #SMOG_SIGHT_SHARE}, in percent: the whole range.
     */
    public static final int FULL_SMOG_SIGHT_SHARE = 100;
    /**
     * The smog density a unit that clears smog takes from a cell in each update without {@link #CLEAR_RATE}.
     */
    public static final int DEFAULT_CLEAR_RATE = 48;

    /**
     * The reach of the smog of a unit of the type when it starts to make smog: the ground distance from it up to which the smog spreads while
     * no complete building seals it; {@code 0} by default, a unit that makes none.
     */
    public static final @NotNull IntProperty SMOG_RADIUS = new IntProperty("smogRadius");
    /**
     * The largest reach the smog of a unit of the type grows to while it makes smog and nothing captured it; {@code 0} by default, a reach
     * that stays at the smog radius ({@link #SMOG_RADIUS}).
     */
    public static final @NotNull IntProperty SMOG_REACH = new IntProperty("smogReach");
    /**
     * The time the reach of the smog of a unit of the type takes to grow by one cell width while nothing captured it; {@code 0} by default,
     * a reach that does not grow.
     */
    public static final @NotNull IntProperty SMOG_GROWTH_TIME = new IntProperty("smogGrowthTime");
    /**
     * The largest reach the smog of a unit of the type grows to while a unit captured it ({@link #CAPTURE}); {@code 0} by default, the
     * reach of a free unit ({@link #SMOG_REACH}).
     */
    public static final @NotNull IntProperty CAPTURED_SMOG_REACH = new IntProperty("capturedSmogReach");
    /**
     * The time the reach of the smog of a unit of the type takes to grow by one cell width while a unit captured it; {@code 0} by default,
     * the growth time of a free unit ({@link #SMOG_GROWTH_TIME}).
     */
    public static final @NotNull IntProperty CAPTURED_SMOG_GROWTH_TIME = new IntProperty("capturedSmogGrowthTime");
    /**
     * The time the reach of the smog of a unit of the type takes to shrink by one cell width while it makes no smog, or while it is beyond
     * its largest reach; {@code 0} by default, a reach that ends at once.
     */
    public static final @NotNull IntProperty SMOG_RECEDE_TIME = new IntProperty("smogRecedeTime");
    /**
     * The distance from a complete unit of the type up to which it clears the smog and keeps it from spreading in; {@code 0} by default, a
     * unit that clears none.
     */
    public static final @NotNull IntProperty CLEAR_RADIUS = new IntProperty("clearRadius");
    /**
     * The smog density a complete unit of the type takes from each cell within its clear radius ({@link #CLEAR_RADIUS}) in each update of the
     * smog, added up over the units that clear a cell; {@value #DEFAULT_CLEAR_RATE} by default.
     */
    public static final @NotNull IntProperty CLEAR_RATE = new IntProperty("clearRate", DEFAULT_CLEAR_RATE);
    /**
     * The smog density down to which a complete unit of the type clears the cells within its clear radius ({@link #CLEAR_RADIUS}), the
     * lowest over the units that clear a cell; {@code 0} by default, a unit that clears the smog away.
     */
    public static final @NotNull IntProperty CLEAR_FLOOR = new IntProperty("clearFloor");
    /**
     * The smog density the smog of a unit of the type gives back in each update to the cells its reach covers while units clear them; the
     * smog of such a unit also spreads over cleared cells; {@code 0} by default, smog that cleared cells keep out.
     */
    public static final @NotNull IntProperty SMOG_REFILL = new IntProperty("smogRefill");
    /**
     * The sight range a complete unit of the type adds to the units of its owner within its clear radius ({@link #CLEAR_RADIUS});
     * {@code 0} by default.
     */
    public static final @NotNull IntProperty SIGHT_BONUS = new IntProperty("sightBonus");
    /**
     * The weapon range a complete unit of the type adds to the units of its owner within its clear radius ({@link #CLEAR_RADIUS});
     * {@code 0} by default.
     */
    public static final @NotNull IntProperty RANGE_BONUS = new IntProperty("rangeBonus");
    /**
     * Whether the smog leaves the sight range of a unit of the type as it is, whatever its faction sees in smog ({@link #SMOG_SIGHT_SHARE});
     * {@code false} by default.
     */
    public static final @NotNull BooleanProperty IGNORES_SMOG = new BooleanProperty("ignoresSmog", false);

    /**
     * The share of its sight range a unit of a faction keeps in smog, in percent, a property of the factions ({@link Faction#KIND});
     * {@value #FULL_SMOG_SIGHT_SHARE} by default, a faction whose units see their whole range in smog.
     */
    public static final @NotNull IntProperty SMOG_SIGHT_SHARE = new IntProperty("smogSightShare", FULL_SMOG_SIGHT_SHARE);
    /**
     * The opacity of the drawn smog for a player of a faction, in percent of the full haze, a property of the factions
     * ({@link Faction#KIND}); {@value #DEFAULT_SMOG_HAZE} by default, which is also the haze of a viewer without a faction.
     */
    public static final @NotNull IntProperty SMOG_HAZE = new IntProperty("smogHaze", DEFAULT_SMOG_HAZE);

    /**
     * The unit tag of the devices a building of the type stands on: it is placed only on a free device of the tag and holds it for as long
     * as it stands; none by default, a building that stands on the ground.
     */
    public static final @NotNull ReferenceProperty<UnitTag> SITE = new ReferenceProperty<>("site", UnitTag.KIND);
    /**
     * Whether a complete building of the type keeps the device it stands on from making smog; {@code false} by default.
     */
    public static final @NotNull BooleanProperty SEALS = new BooleanProperty("seals", false);
    /**
     * The unit tag of the devices a unit of the type captures: a unit becomes the type only within its reach ({@link #CAPTURE_REACH}) of a
     * free device of the tag and holds the device for as long as it is of the type; none by default.
     */
    public static final @NotNull ReferenceProperty<UnitTag> CAPTURE = new ReferenceProperty<>("capture", UnitTag.KIND);
    /**
     * The largest distance between the edges of a unit of the type and of the device it captures; {@code 0} by default.
     */
    public static final @NotNull IntProperty CAPTURE_REACH = new IntProperty("captureReach");
    /**
     * The amount of each resource kind a complete unit of the type earns its owner per second while it holds a device that runs; none by
     * default.
     */
    public static final @NotNull AmountsProperty<ResourceKind> INCOME = new AmountsProperty<>("income", ResourceKind.KIND);
    /**
     * The time after which a unit of the type starts a stopped device it captured again; {@code 0} by default, a unit that starts none.
     */
    public static final @NotNull IntProperty RESTART_TIME = new IntProperty("restartTime");

    /**
     * The unit type a device of the type becomes when it is shut down; none by default, a unit that cannot be shut down.
     */
    public static final @NotNull ReferenceProperty<UnitType> STOPPED = new ReferenceProperty<>("stopped", UnitType.KIND);
    /**
     * The unit type a stopped device of the type becomes when it is started again; none by default, a unit that is not a stopped device.
     */
    public static final @NotNull ReferenceProperty<UnitType> RUNNING = new ReferenceProperty<>("running", UnitType.KIND);
    /**
     * The time a unit of the type works at a device to shut it down; {@code 0} by default, a unit that shuts none down.
     */
    public static final @NotNull IntProperty SHUTDOWN_TIME = new IntProperty("shutdownTime");

    /**
     * The height above the position of a unit of the type at which its plume rises while it makes smog, in world units; {@code 0} by default.
     */
    public static final @NotNull IntProperty PLUME_HEIGHT = new IntProperty("plumeHeight");
    /**
     * The size of the plume of a unit of the type in percent of the plume's picture; {@code 0} by default, a unit without plume.
     */
    public static final @NotNull IntProperty PLUME_SCALE = new IntProperty("plumeScale");

    private static final @NotNull List<@NotNull TypeProperty<?>> PROPERTIES = List.of(
            SMOG_RADIUS, SMOG_REACH, SMOG_GROWTH_TIME, CAPTURED_SMOG_REACH, CAPTURED_SMOG_GROWTH_TIME, SMOG_RECEDE_TIME, CLEAR_RADIUS,
            CLEAR_RATE, CLEAR_FLOOR, SMOG_REFILL, SIGHT_BONUS, RANGE_BONUS, IGNORES_SMOG, SITE, SEALS, CAPTURE, CAPTURE_REACH, INCOME,
            RESTART_TIME, STOPPED, RUNNING, SHUTDOWN_TIME, PLUME_HEIGHT, PLUME_SCALE
    );
    private static final @NotNull List<@NotNull TypeProperty<?>> FACTION_PROPERTIES = List.of(
            SMOG_SIGHT_SHARE, SMOG_HAZE
    );

    /**
     * @return the properties of the unit types for the devices and the smog in registration order
     */
    public static @NotNull List<@NotNull TypeProperty<?>> getProperties() {
        return PROPERTIES;
    }

    /**
     * @return the properties of the factions ({@link Faction#KIND}) for the smog in registration order
     */
    public static @NotNull List<@NotNull TypeProperty<?>> getFactionProperties() {
        return FACTION_PROPERTIES;
    }

    private DeviceProperties() {
    }
}
