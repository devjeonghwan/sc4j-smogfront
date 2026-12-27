package org.fogofwarlabs.sc4j.smogfront.ability;

import org.fogofwarlabs.sc4j.engine.ability.AbilityEffect;
import org.fogofwarlabs.sc4j.engine.content.type.CapacityKind;
import org.fogofwarlabs.sc4j.engine.content.type.ResourceKind;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lists the effects of the game's abilities by the names the ability orders give ({@link AbilityProperties#EFFECT}).
 */
public final class AbilityEffectUtils {
    /**
     * Creates the effects of the game's abilities.
     *
     * @param alloy  the resource kind the game's units cost
     * @param supply the capacity kind the game's units use
     * @return the effects by name
     */
    public static @NotNull Map<@NotNull String, @NotNull AbilityEffect> create(@NotNull ResourceKind alloy, @NotNull CapacityKind supply) {
        Map<String, AbilityEffect> effects = new LinkedHashMap<>();

        effects.put(HealEffect.NAME, new HealEffect());
        effects.put(HasteEffect.NAME, new HasteEffect());
        effects.put(ControlEffect.NAME, new ControlEffect());
        effects.put(DamageOverTimeEffect.NAME, new DamageOverTimeEffect());
        effects.put(PulseEffect.NAME, new PulseEffect());
        effects.put(StopDeviceEffect.NAME, new StopDeviceEffect());
        effects.put(SeizeDeviceEffect.NAME, new SeizeDeviceEffect());
        effects.put(RebuildEffect.NAME, new RebuildEffect(alloy, supply));

        return effects;
    }

    private AbilityEffectUtils() {
    }
}
