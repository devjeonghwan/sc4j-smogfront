package org.fogofwarlabs.sc4j.smogfront.rules;

import org.fogofwarlabs.sc4j.engine.content.definition.UnitProperties;
import org.fogofwarlabs.sc4j.engine.content.definition.UpgradeProperties;
import org.fogofwarlabs.sc4j.engine.content.registry.ContentRegistry;
import org.fogofwarlabs.sc4j.engine.content.type.*;
import org.fogofwarlabs.sc4j.engine.rules.combat.WeaponMount;
import org.fogofwarlabs.sc4j.engine.rules.modifier.UpgradeLevelModifier;
import org.fogofwarlabs.sc4j.smogfront.content.CombatProperties;
import org.fogofwarlabs.sc4j.smogfront.content.SmogfrontContent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Registers what the levels of the game's upgrades change, as the content declares it ({@link CombatProperties#ARMOR_BONUS},
 * {@link CombatProperties#DAMAGE_BONUS}): each level adds armor to the unit types of the upgrade's faction, or damage to the weapons those unit
 * types mount.
 */
public final class UpgradeEffectUtils {
    /**
     * Adds the stat modifiers of every upgrade of the game's content to a content registry.
     *
     * @param registry the open content registry of a game definition, with the content registered
     * @param content  the game's content
     * @throws IllegalStateException if the registration is closed
     */
    public static void register(@NotNull ContentRegistry registry, @NotNull SmogfrontContent content) {
        for (UpgradeType upgrade : content.getUpgrades()) {
            Faction faction = content.findValue(upgrade, UpgradeProperties.FACTION);
            int armor = getAmount(content.findValue(upgrade, CombatProperties.ARMOR_BONUS));
            int damage = getAmount(content.findValue(upgrade, CombatProperties.DAMAGE_BONUS));
            boolean unitsOnly = Boolean.TRUE.equals(content.findValue(upgrade, CombatProperties.UNITS_ONLY));

            if (armor > 0) {
                List<UnitType> armored = collectUnitTypes(content, faction, unitsOnly);

                registry.addModifier(Stat.ARMOR, new UpgradeLevelModifier<>(upgrade, armor, armored.toArray(new UnitType[0])));
            }

            if (damage > 0) {
                addDamage(registry, content, upgrade, faction, damage);
            }
        }
    }

    private static int getAmount(@Nullable Integer value) {
        return value != null ? value : 0;
    }

    /**
     * Collects the unit types of a faction, without the buildings and building vehicles ({@link SmogfrontContent#getBaseTag()}) if asked.
     */
    private static @NotNull List<@NotNull UnitType> collectUnitTypes(@NotNull SmogfrontContent content, @Nullable Faction faction,
                                                                     boolean unitsOnly) {
        List<UnitType> collected = new ArrayList<>();

        for (UnitType type : content.getUnitTypes()) {
            Set<UnitTag> tags = content.findValue(type, UnitProperties.TAGS);
            boolean base = tags != null && tags.contains(content.getBaseTag());

            if (content.findValue(type, UnitProperties.FACTION) == faction && !(unitsOnly && base)) {
                collected.add(type);
            }
        }

        return collected;
    }

    /**
     * Adds the damage of an upgrade to the weapons of the unit types of a faction: one modifier for the weapons that take the upgrade's amount
     * and one for each weapon that names its own ({@link CombatProperties#UPGRADE_DAMAGE}).
     */
    private static void addDamage(@NotNull ContentRegistry registry, @NotNull SmogfrontContent content, @NotNull UpgradeType upgrade,
                                  @Nullable Faction faction, int damage) {
        List<WeaponType> seen = new ArrayList<>();
        List<WeaponType> plain = new ArrayList<>();

        for (UnitType type : collectUnitTypes(content, faction, false)) {
            List<WeaponMount> mounts = content.findValue(type, UnitProperties.WEAPONS);

            for (WeaponMount mount : mounts != null ? mounts : List.<WeaponMount>of()) {
                WeaponType weapon = mount.getWeapon();

                if (seen.contains(weapon)) {
                    continue;
                }

                seen.add(weapon);

                int own = getAmount(content.findValue(weapon, CombatProperties.UPGRADE_DAMAGE));

                if (own > 0) {
                    registry.addModifier(Stat.WEAPON_DAMAGE, new UpgradeLevelModifier<>(upgrade, own, weapon));
                } else {
                    plain.add(weapon);
                }
            }
        }

        if (!plain.isEmpty()) {
            registry.addModifier(Stat.WEAPON_DAMAGE, new UpgradeLevelModifier<>(upgrade, damage, plain.toArray(new WeaponType[0])));
        }
    }

    private UpgradeEffectUtils() {
    }
}
