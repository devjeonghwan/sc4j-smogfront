package org.fogofwarlabs.sc4j.smogfront.cheat;

/**
 * Tells what a player is shown of the map beyond the sight of the player's units.
 */
public enum MapReveal {
    /**
     * Nothing: the player sees what the player's units see.
     */
    NONE,
    /**
     * Every position and every unit that is not hidden from the player, such as by smog.
     */
    DETECTED,
    /**
     * Every position and every unit.
     */
    ALL
}
