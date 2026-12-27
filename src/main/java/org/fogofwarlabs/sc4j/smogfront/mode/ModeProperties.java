package org.fogofwarlabs.sc4j.smogfront.mode;

import org.fogofwarlabs.sc4j.engine.content.definition.UnitProperties;
import org.fogofwarlabs.sc4j.engine.content.property.ConstantProperty;
import org.fogofwarlabs.sc4j.engine.content.property.ReferenceProperty;
import org.fogofwarlabs.sc4j.engine.content.property.TypeProperty;
import org.fogofwarlabs.sc4j.engine.content.type.AnimationKind;
import org.fogofwarlabs.sc4j.engine.content.type.OrderType;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Declares the properties of the modes. A mode is a unit type, and a unit switches its mode by a transformation
 * ({@link UnitProperties#TRANSFORMATIONS}): the unit types ({@link UnitType#KIND}) name the order that turns a unit into them, the order types
 * ({@link OrderType#KIND}) what the order does and what the unit plays while it transforms.
 */
public final class ModeProperties {
    /**
     * The order that turns a unit into the type by a transformation; none by default.
     */
    public static final @NotNull ReferenceProperty<OrderType> MODE_ORDER = new ReferenceProperty<>("modeOrder", OrderType.KIND);

    /**
     * What an order type does to the mode of a unit, a constant of the order types; {@link ModeKind#NONE} by default, an order that switches
     * no mode.
     */
    public static final @NotNull ConstantProperty<ModeKind> KIND = new ConstantProperty<>("mode", ModeKind.NONE, ModeKind::readJson);
    /**
     * The animation a unit plays while it transforms by the order type; none by default, a unit that plays what it plays without
     * transformation.
     */
    public static final @NotNull ReferenceProperty<AnimationKind> ANIMATION = new ReferenceProperty<>("animation", AnimationKind.KIND);

    private static final @NotNull List<@NotNull TypeProperty<?>> UNIT_PROPERTIES = List.of(
            MODE_ORDER
    );
    private static final @NotNull List<@NotNull TypeProperty<?>> ORDER_PROPERTIES = List.of(
            KIND, ANIMATION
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

    private ModeProperties() {
    }
}
