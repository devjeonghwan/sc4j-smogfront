package org.fogofwarlabs.sc4j.smogfront.air;

import org.fogofwarlabs.sc4j.engine.content.definition.UnitProperties;
import org.fogofwarlabs.sc4j.engine.content.property.IntProperty;
import org.fogofwarlabs.sc4j.engine.content.property.TypeProperty;
import org.fogofwarlabs.sc4j.engine.content.table.TypeTable;
import org.fogofwarlabs.sc4j.engine.content.type.MovementLayer;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Declares the properties of the air units, and tells air units from the others.
 * <p>
 * A unit type is an air unit when its movement layer is the engine's air layer ({@link MovementLayer#AIR}): it flies straight over cliffs,
 * buildings and units, collides with nothing, is hit only by weapons whose targets name the air layer, and is never hidden by the smog under
 * it. It flies at its flight height ({@link #FLIGHT_HEIGHT}, {@link FlightSystem#getAltitude}), and the client draws its shadow apart from
 * it by its altitude.
 */
public final class AirProperties {
    /**
     * The height in world units an air unit of the type flies at, which sets how far from it the client draws its shadow; {@code 0} by
     * default.
     */
    public static final @NotNull IntProperty FLIGHT_HEIGHT = new IntProperty("flightHeight");

    private static final @NotNull List<@NotNull TypeProperty<?>> PROPERTIES = List.of(
            FLIGHT_HEIGHT
    );

    /**
     * @return the properties the game adds to the unit types in registration order
     */
    public static @NotNull List<@NotNull TypeProperty<?>> getProperties() {
        return PROPERTIES;
    }

    /**
     * Checks whether a unit type is an air unit.
     *
     * @param table the unit type table of the game
     * @param type  the unit type, or {@code null} for none
     * @return {@code true} if the movement layer of the type is the air layer, {@code false} otherwise
     */
    public static boolean isAirborne(@NotNull TypeTable<UnitType> table, @Nullable UnitType type) {
        return type != null && MovementLayer.AIR.equals(table.get(UnitProperties.MOVEMENT_LAYER, type));
    }

    private AirProperties() {
    }
}
