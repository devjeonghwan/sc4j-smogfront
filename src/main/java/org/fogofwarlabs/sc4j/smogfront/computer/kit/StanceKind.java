package org.fogofwarlabs.sc4j.smogfront.computer.kit;

/**
 * Names what a mobile unit gains from the mode in which it stands still ({@link UnitCatalog#findStanceKind}).
 */
public enum StanceKind {
    /**
     * An armed unit that stands armed, such as a braced one.
     */
    BRACE,
    /**
     * An unarmed unit that stands armed.
     */
    SIEGE,
    /**
     * A unit that clears smog while it stands.
     */
    CLEANER
}
