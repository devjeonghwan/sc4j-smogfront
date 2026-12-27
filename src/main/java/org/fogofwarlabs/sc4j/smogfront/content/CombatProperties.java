package org.fogofwarlabs.sc4j.smogfront.content;

import org.fogofwarlabs.sc4j.engine.content.property.BooleanProperty;
import org.fogofwarlabs.sc4j.engine.content.property.ConstantProperty;
import org.fogofwarlabs.sc4j.engine.content.property.IntProperty;
import org.fogofwarlabs.sc4j.engine.content.type.MotionProfile;
import org.fogofwarlabs.sc4j.engine.content.type.UpgradeType;
import org.fogofwarlabs.sc4j.engine.content.type.WeaponType;
import org.jetbrains.annotations.NotNull;

/**
 * Declares the properties the game adds to the upgrades ({@link UpgradeType#KIND}), the weapons ({@link WeaponType#KIND}) and the motion
 * profiles of projectiles ({@link MotionProfile#KIND}).
 */
public final class CombatProperties {
    /**
     * The armor each level of the upgrade adds to the unit types of its faction; {@code 0} by default.
     */
    public static final @NotNull IntProperty ARMOR_BONUS = new IntProperty("armorBonus");
    /**
     * The damage each level of the upgrade adds to the weapons of the unit types of its faction; {@code 0} by default. A weapon may name its
     * own amount ({@link #UPGRADE_DAMAGE}).
     */
    public static final @NotNull IntProperty DAMAGE_BONUS = new IntProperty("damageBonus");
    /**
     * Whether the armor of the upgrade leaves out the buildings and the building vehicles of its faction; {@code false} by default.
     */
    public static final @NotNull BooleanProperty UNITS_ONLY = new BooleanProperty("unitsOnly", false);

    /**
     * The damage each level of a damage upgrade adds to the weapon in place of the upgrade's amount; {@code 0} by default, the upgrade's amount.
     */
    public static final @NotNull IntProperty UPGRADE_DAMAGE = new IntProperty("upgradeDamage");

    /**
     * The resource id of the picture of a projectile of the motion profile, which points to the right, a constant; empty by default, a
     * projectile that is not drawn.
     */
    public static final @NotNull ConstantProperty<String> PICTURE = new ConstantProperty<>("picture", "", SmogfrontUnitProperties::readSheet);
    /**
     * The resource id of the sprite sheet of the effect that plays where a projectile of the motion profile ends, a constant; empty by default,
     * a flight that ends without effect.
     */
    public static final @NotNull ConstantProperty<String> IMPACT = new ConstantProperty<>("impact", "", SmogfrontUnitProperties::readSheet);
    /**
     * How high the picture of a projectile of the motion profile arcs over its flight, in percent of the length of the flight; {@code 0} by
     * default, a flight on the ground's plane. The picture follows the arc and points along it.
     */
    public static final @NotNull IntProperty LOB = new IntProperty("lob");

    /**
     * The resource id of the sprite sheet of the effect that plays where a shot of the weapon that fires no projectile hits, at the edge of
     * the target toward the attacker, a constant; empty by default, a hit without effect.
     */
    public static final @NotNull ConstantProperty<String> HIT_EFFECT = new ConstantProperty<>("hitEffect", "", SmogfrontUnitProperties::readSheet);
    /**
     * Whether a shot of the weapon flashes at the muzzles of the attacker; {@code false} by default, as for a weapon that throws or strikes.
     */
    public static final @NotNull BooleanProperty MUZZLE_FLASH = new BooleanProperty("muzzleFlash", false);

    private CombatProperties() {
    }
}
