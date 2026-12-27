package org.fogofwarlabs.sc4j.smogfront.content;

import org.fogofwarlabs.sc4j.engine.content.property.ReferenceProperty;
import org.fogofwarlabs.sc4j.engine.content.type.OrderType;
import org.fogofwarlabs.sc4j.engine.content.type.SoundType;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.content.type.WeaponType;
import org.jetbrains.annotations.NotNull;

/**
 * Declares the properties that name the sounds of the weapons ({@link WeaponType#KIND}), the unit types ({@link UnitType#KIND}) and the order
 * types ({@link OrderType#KIND}). Each names a sound type the content file declares ({@link SoundType#KIND}); the client plays the pack sound
 * of the same name, or one of its variants {@code <name>-1}, {@code <name>-2} and so on.
 */
public final class SoundProperties {
    /**
     * The sound of a shot of the weapon, played at the unit that fires; none by default, a silent weapon.
     */
    public static final @NotNull ReferenceProperty<SoundType> FIRE_SOUND = new ReferenceProperty<>("fireSound", SoundType.KIND);
    /**
     * The sound played where a projectile of the weapon ends its flight; none by default, a silent impact.
     */
    public static final @NotNull ReferenceProperty<SoundType> IMPACT_SOUND = new ReferenceProperty<>("impactSound", SoundType.KIND);

    /**
     * The sound played where a unit of the type dies; none by default, a silent death.
     */
    public static final @NotNull ReferenceProperty<SoundType> DEATH_SOUND = new ReferenceProperty<>("deathSound", SoundType.KIND);
    /**
     * The sound played at a unit of the type that loses hit points; none by default, a silent hit.
     */
    public static final @NotNull ReferenceProperty<SoundType> HIT_SOUND = new ReferenceProperty<>("hitSound", SoundType.KIND);

    /**
     * The sound played at a unit that starts the order, such as a mode switch; none by default, a silent order.
     */
    public static final @NotNull ReferenceProperty<SoundType> ORDER_SOUND = new ReferenceProperty<>("sound", SoundType.KIND);

    private SoundProperties() {
    }
}
