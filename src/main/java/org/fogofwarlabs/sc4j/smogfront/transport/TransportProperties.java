package org.fogofwarlabs.sc4j.smogfront.transport;

import org.fogofwarlabs.sc4j.engine.content.property.BooleanProperty;
import org.fogofwarlabs.sc4j.engine.content.property.TypeProperty;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Declares the game's own properties of the unit types ({@link UnitType#KIND}) that carry something.
 */
public final class TransportProperties {
    /**
     * Whether a transport of the type lifts wrecks; {@code false} by default.
     */
    public static final @NotNull BooleanProperty LIFTS_WRECKS = new BooleanProperty("liftsWrecks", false);

    private static final @NotNull List<@NotNull TypeProperty<?>> UNIT_PROPERTIES = List.of(
            LIFTS_WRECKS
    );

    /**
     * @return the properties of the unit types in registration order
     */
    public static @NotNull List<@NotNull TypeProperty<?>> getUnitProperties() {
        return UNIT_PROPERTIES;
    }

    private TransportProperties() {
    }
}
