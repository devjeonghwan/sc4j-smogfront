package org.fogofwarlabs.sc4j.smogfront.caligo;

import org.fogofwarlabs.sc4j.engine.content.property.*;
import org.fogofwarlabs.sc4j.engine.content.type.*;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Declares the properties the game adds for the camps and bands, the smog trait, the condensers, the tether and the clouds: those of the unit
 * types ({@link UnitType#KIND}), those of the weapons ({@link WeaponType#KIND}), those of the orders ({@link OrderType#KIND}) and the
 * capacity every player gets for a faction ({@link Faction#KIND}).
 * <p>
 * A camp is a unit type with a band: the unit type of its members ({@link #BAND}) and the number of members it keeps ({@link #BAND_SIZE}).
 * Each level of a camp is its own unit type, reached by a mode switch; the members of a camp get the bonuses of the camp's current type.
 * A cloud is a unit an ability puts down for the duration of the ability ({@link #CLOUD}); its type may make smog, hurt the units around it
 * ({@link #GAS_DAMAGE}) and show a puff now and then ({@link #PUFF}).
 * Distances are world units, times are ticks, rates are per minute and shares are percent.
 */
public final class CaligoProperties {
    /**
     * The unit type of the members of a camp of the type; none by default, a unit type that keeps no band.
     */
    public static final @NotNull ReferenceProperty<UnitType> BAND = new ReferenceProperty<>("band", UnitType.KIND);
    /**
     * The number of members a camp of the type keeps; {@code 0} by default.
     */
    public static final @NotNull IntProperty BAND_SIZE = new IntProperty("bandSize");
    /**
     * The level of a camp of the type, {@code 1} to {@code 3}; {@code 0} by default, a unit type that is no camp.
     */
    public static final @NotNull IntProperty CAMP_LEVEL = new IntProperty("campLevel");
    /**
     * The hit points the members of a camp of the type get, in percent of the hit points of their type; {@code 0} by default.
     */
    public static final @NotNull IntProperty BAND_HIT_POINTS = new IntProperty("bandHitPoints");
    /**
     * The damage the weapons of the members of a camp of the type add to each hit; {@code 0} by default.
     */
    public static final @NotNull IntProperty BAND_DAMAGE = new IntProperty("bandDamage");
    /**
     * The armor the members of a camp of the type get; {@code 0} by default.
     */
    public static final @NotNull IntProperty BAND_ARMOR = new IntProperty("bandArmor");

    /**
     * The hit points a complete unit of the type regains per minute while it stands in smog; {@code 0} by default.
     */
    public static final @NotNull IntProperty SMOG_REGENERATION = new IntProperty("smogRegeneration");
    /**
     * Whether a unit of the type that stands in smog stays hidden from an enemy beside it; {@code false} by default, a unit that an enemy
     * beside it sees.
     */
    public static final @NotNull BooleanProperty SMOG_SHROUD = new BooleanProperty("smogShroud", false);
    /**
     * The armor a unit of the type gets while it stands in smog; {@code 0} by default.
     */
    public static final @NotNull IntProperty SMOG_ARMOR = new IntProperty("smogArmor");

    /**
     * The condensate a complete unit of the type earns per minute in smog of the full density; {@code 0} by default, a unit that earns none.
     */
    public static final @NotNull IntProperty CONDENSE_RATE = new IntProperty("condenseRate");
    /**
     * The distance around a unit of the type over which the density of the smog it earns from is averaged; {@code 0} by default, the cell of
     * the unit only.
     */
    public static final @NotNull IntProperty CONDENSE_RADIUS = new IntProperty("condenseRadius");
    /**
     * The smallest distance between a unit of the type and another unit that earns condensate from smog; {@code 0} by default.
     */
    public static final @NotNull IntProperty CONDENSE_SPACING = new IntProperty("condenseSpacing");

    /**
     * The share by which a hit of the weapon lowers the speed of the unit it hits; {@code 0} by default, a weapon that slows nothing.
     */
    public static final @NotNull IntProperty TETHER_SLOW = new IntProperty("tetherSlow");
    /**
     * The ticks the slow of a hit of the weapon lasts; {@code 0} by default.
     */
    public static final @NotNull IntProperty TETHER_TIME = new IntProperty("tetherTime");
    /**
     * The damage a hit of the weapon adds to a unit it slows; {@code 0} by default.
     */
    public static final @NotNull IntProperty TETHER_DAMAGE = new IntProperty("tetherDamage");
    /**
     * The unit tags of the units the hits of the weapon do not slow; none by default.
     */
    public static final @NotNull ReferenceListProperty<UnitTag> TETHER_IMMUNE = new ReferenceListProperty<>("tetherImmune", UnitTag.KIND);

    /**
     * The hit points a cloud of the type takes per second from each enemy ground unit within its gas radius; {@code 0} by default, a cloud
     * that hurts nobody.
     */
    public static final @NotNull IntProperty GAS_DAMAGE = new IntProperty("gasDamage");
    /**
     * The share by which a cloud of the type lowers the speed of each enemy ground unit within its gas radius; {@code 0} by default.
     */
    public static final @NotNull IntProperty GAS_SLOW = new IntProperty("gasSlow");
    /**
     * The distance around a cloud of the type within which it hurts and slows enemy ground units; {@code 0} by default.
     */
    public static final @NotNull IntProperty GAS_RADIUS = new IntProperty("gasRadius");
    /**
     * The unit type a cloud of the type puts down and removes at once, so that the death effect of that type shows; none by default.
     */
    public static final @NotNull ReferenceProperty<UnitType> PUFF = new ReferenceProperty<>("puff", UnitType.KIND);
    /**
     * The ticks between two puffs of a cloud of the type; {@code 0} by default, a cloud that puffs only when it is put down.
     */
    public static final @NotNull IntProperty PUFF_INTERVAL = new IntProperty("puffInterval");

    /**
     * The unit type of the cloud an ability puts down at its point, or at its caster if it has no point; none by default.
     */
    public static final @NotNull ReferenceProperty<UnitType> CLOUD = new ReferenceProperty<>("cloud", UnitType.KIND);

    /**
     * The capacity every player gets for the faction when the game starts; none by default.
     */
    public static final @NotNull AmountsProperty<CapacityKind> BASE_CAPACITY = new AmountsProperty<>("baseCapacity", CapacityKind.KIND);

    private static final @NotNull List<@NotNull TypeProperty<?>> UNIT_PROPERTIES = List.of(
            BAND, BAND_SIZE, CAMP_LEVEL, BAND_HIT_POINTS, BAND_DAMAGE, BAND_ARMOR, SMOG_REGENERATION, SMOG_SHROUD, SMOG_ARMOR,
            CONDENSE_RATE, CONDENSE_RADIUS, CONDENSE_SPACING, GAS_DAMAGE, GAS_SLOW, GAS_RADIUS, PUFF, PUFF_INTERVAL
    );

    private static final @NotNull List<@NotNull TypeProperty<?>> WEAPON_PROPERTIES = List.of(
            TETHER_SLOW, TETHER_TIME, TETHER_DAMAGE, TETHER_IMMUNE
    );

    private static final @NotNull List<@NotNull TypeProperty<?>> ORDER_PROPERTIES = List.of(
            CLOUD
    );

    private static final @NotNull List<@NotNull TypeProperty<?>> FACTION_PROPERTIES = List.of(
            BASE_CAPACITY
    );

    /**
     * @return the properties of the unit types in registration order
     */
    public static @NotNull List<@NotNull TypeProperty<?>> getUnitProperties() {
        return UNIT_PROPERTIES;
    }

    /**
     * @return the properties of the weapons in registration order
     */
    public static @NotNull List<@NotNull TypeProperty<?>> getWeaponProperties() {
        return WEAPON_PROPERTIES;
    }

    /**
     * @return the properties of the orders in registration order
     */
    public static @NotNull List<@NotNull TypeProperty<?>> getOrderProperties() {
        return ORDER_PROPERTIES;
    }

    /**
     * @return the properties of the factions in registration order
     */
    public static @NotNull List<@NotNull TypeProperty<?>> getFactionProperties() {
        return FACTION_PROPERTIES;
    }

    private CaligoProperties() {
    }
}
