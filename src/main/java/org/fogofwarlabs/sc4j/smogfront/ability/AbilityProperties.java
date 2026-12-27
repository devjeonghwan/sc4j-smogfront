package org.fogofwarlabs.sc4j.smogfront.ability;

import org.fogofwarlabs.sc4j.base.json.JsonObjectReader;
import org.fogofwarlabs.sc4j.engine.ability.AbilityCast;
import org.fogofwarlabs.sc4j.engine.ability.AbilityEffect;
import org.fogofwarlabs.sc4j.engine.content.definition.UnitProperties;
import org.fogofwarlabs.sc4j.engine.content.property.*;
import org.fogofwarlabs.sc4j.engine.content.type.OrderType;
import org.fogofwarlabs.sc4j.engine.content.type.TechType;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.List;

/**
 * Declares the game's own properties of the energy and the abilities: the energy rate of the unit types ({@link UnitType#KIND}), the values of
 * the effects of the order types ({@link OrderType#KIND}) that are abilities, and those of the techs ({@link TechType#KIND}) that raise the
 * maximum energy, add armor to air units or need another tech.
 * <p>
 * An ability is an order type with an effect ({@link #EFFECT}); a unit type lists the abilities it has ({@link UnitProperties#ABILITIES}). The
 * target kind of the order type says what the ability is aimed at: {@code none} for the caster itself, {@code point} for a place, {@code unit} for
 * a unit. Energy is in whole points, distances in world units and times in ticks.
 */
public final class AbilityProperties {
    /**
     * The energy a complete unit of the type gains per minute; {@code 0} by default.
     */
    public static final @NotNull IntProperty ENERGY_RATE = new IntProperty("energyRate");

    /**
     * The name of the effect of an ability order ({@link AbilityEffect}), a constant of the order types; empty by default, an order that is
     * no ability.
     */
    public static final @NotNull ConstantProperty<String> EFFECT = new ConstantProperty<>("effect", "", AbilityProperties::readName);
    /**
     * The radius of the area an ability takes effect in around its point; {@code 0} by default, an ability without area.
     */
    public static final @NotNull IntProperty RADIUS = new IntProperty("radius");
    /**
     * The ticks the effect of an ability lasts; {@code 0} by default, an effect that ends at once.
     */
    public static final @NotNull IntProperty DURATION = new IntProperty("duration");
    /**
     * The amount of an ability's effect, such as hit points or damage; {@code 0} by default.
     */
    public static final @NotNull IntProperty AMOUNT = new IntProperty("amount");
    /**
     * The share of an ability's effect in percent, such as a change of speed; {@code 0} by default.
     */
    public static final @NotNull IntProperty PERCENT = new IntProperty("percent");
    /**
     * The distance an ability moves the units it hits; {@code 0} by default.
     */
    public static final @NotNull IntProperty DISTANCE = new IntProperty("distance");

    /**
     * The largest energy a tech adds to each unit with an energy pool of the player that researched it; {@code 0} by default.
     */
    public static final @NotNull IntProperty ENERGY_BONUS = new IntProperty("energyBonus");
    /**
     * The armor a tech adds to each air unit of the player that researched it and of the tech's faction; {@code 0} by default.
     */
    public static final @NotNull IntProperty AIR_ARMOR_BONUS = new IntProperty("airArmorBonus");
    /**
     * The tech a tech needs before it can be researched; none by default.
     */
    public static final @NotNull ReferenceProperty<TechType> REQUIRED_TECH = new ReferenceProperty<>("requiresTech", TechType.KIND);

    private static final @NotNull List<@NotNull TypeProperty<?>> UNIT_PROPERTIES = List.of(
            ENERGY_RATE
    );
    private static final @NotNull List<@NotNull TypeProperty<?>> ORDER_PROPERTIES = List.of(
            EFFECT, RADIUS, DURATION, AMOUNT, PERCENT, DISTANCE
    );
    private static final @NotNull List<@NotNull TypeProperty<?>> TECH_PROPERTIES = List.of(
            ENERGY_BONUS, AIR_ARMOR_BONUS, REQUIRED_TECH
    );

    /**
     * @return the properties of the unit types in registration order
     */
    public static @NotNull List<@NotNull TypeProperty<?>> getUnitProperties() {
        return UNIT_PROPERTIES;
    }

    /**
     * @return the properties of the order types in registration order
     */
    public static @NotNull List<@NotNull TypeProperty<?>> getOrderProperties() {
        return ORDER_PROPERTIES;
    }

    /**
     * @return the properties of the techs in registration order
     */
    public static @NotNull List<@NotNull TypeProperty<?>> getTechProperties() {
        return TECH_PROPERTIES;
    }

    /**
     * Returns the value of a property of the ability of a cast.
     *
     * @param cast     the cast
     * @param property the property, one of the order types
     * @return the value the ability order gives the property, else its default value
     */
    public static int getValue(@NotNull AbilityCast cast, @NotNull IntProperty property) {
        return cast.getGame().getContent().getTable(OrderType.KIND).get(property, cast.getAbility());
    }

    private static @NotNull String readName(@NotNull Object value, @NotNull String location, @NotNull PropertyReadContext context) throws IOException {
        return JsonObjectReader.toText(value, location);
    }

    private AbilityProperties() {
    }
}
