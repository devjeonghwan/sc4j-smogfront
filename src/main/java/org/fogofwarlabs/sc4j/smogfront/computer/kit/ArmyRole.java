package org.fogofwarlabs.sc4j.smogfront.computer.kit;

/**
 * Names the role of an army unit type, read from its properties ({@link FactionKit}).
 */
public enum ArmyRole {
    /**
     * A fast unit with a short-range weapon.
     */
    RAIDER,
    /**
     * A unit with a mid-range weapon.
     */
    LINE,
    /**
     * A unit that fights in contact.
     */
    TANK,
    /**
     * A unit with a long-range weapon.
     */
    SUPPORT,
    /**
     * A unit that fights only after it is set up.
     */
    SIEGE,
    /**
     * A unit that clears smog after it is deployed.
     */
    CLEANER,
    /**
     * An armed unit whose weapons hit only air units.
     */
    ANTI_AIR,
    /**
     * An unarmed unit that uses abilities.
     */
    SPECIALIST,
    /**
     * A unit that carries units or lifts wrecks.
     */
    TRANSPORT
}
