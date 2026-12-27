package org.fogofwarlabs.sc4j.smogfront.content;

import org.fogofwarlabs.sc4j.engine.content.property.*;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Declares the properties the game adds to the unit types ({@link UnitType#KIND}) for the wrecks, the repairs and the module swaps: what a
 * destroyed unit leaves, who gathers from a wreck and where a wreck counts more, who repairs and how fast, and what a module costs and
 * where it is fitted.
 * <p>
 * Shares and rates are percent, costs are alloy.
 */
public final class WorkProperties {
    /**
     * The unit type of the wreck a destroyed unit of the type leaves; none by default, a unit that leaves nothing.
     */
    public static final @NotNull ReferenceProperty<UnitType> WRECK = new ReferenceProperty<>("wreck", UnitType.KIND);
    /**
     * The share of the alloy cost of the type its wreck holds, in percent; {@code 0} by default.
     */
    public static final @NotNull IntProperty WRECK_SHARE = new IntProperty("wreckShare");
    /**
     * Whether a worker of the type gathers from wrecks; {@code false} by default.
     */
    public static final @NotNull BooleanProperty SALVAGES = new BooleanProperty("salvages", false);
    /**
     * What the alloy of a wreck counts when it is delivered to a drop-off of the type, in percent of the carried amount; {@code 0} by
     * default, a drop-off at which it counts as it is.
     */
    public static final @NotNull IntProperty WRECK_BONUS = new IntProperty("wreckBonus");

    /**
     * The speed at which a unit of the type repairs, in percent of the speed at which the repaired unit was built; {@code 0} by default, a
     * unit that repairs nothing.
     */
    public static final @NotNull IntProperty REPAIR_RATE = new IntProperty("repairRate");
    /**
     * Whether a unit of the type repairs without cost; {@code false} by default.
     */
    public static final @NotNull BooleanProperty REPAIR_FREE = new BooleanProperty("repairFree", false);

    /**
     * Whether units swap their modules near a complete unit of the type; {@code false} by default.
     */
    public static final @NotNull BooleanProperty SWAP_STATION = new BooleanProperty("swapStation", false);
    /**
     * The unit types a swap station of the type swaps units to; empty by default, a station that swaps every module.
     */
    public static final @NotNull ReferenceListProperty<UnitType> SWAP_MODULES = new ReferenceListProperty<>("swapModules", UnitType.KIND);

    private static final @NotNull List<@NotNull TypeProperty<?>> PROPERTIES = List.of(
            WRECK, WRECK_SHARE, SALVAGES, WRECK_BONUS, REPAIR_RATE, REPAIR_FREE, SWAP_STATION, SWAP_MODULES
    );

    /**
     * @return the properties of the wrecks, the repairs and the module swaps in registration order
     */
    public static @NotNull List<@NotNull TypeProperty<?>> getProperties() {
        return PROPERTIES;
    }

    private WorkProperties() {
    }
}
