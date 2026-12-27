package org.fogofwarlabs.sc4j.smogfront.computer;

/**
 * Names what a computer player counts of its own play ({@link ComputerTally}).
 */
public enum ComputerDeed {
    /**
     * A command of any kind.
     */
    COMMAND,
    /**
     * An income building ordered on a site of its own, such as a vent.
     */
    EXTRACTOR,
    /**
     * An income building ordered beside a device it captures, such as a stack.
     */
    TAP,
    /**
     * A worker sent to shut a device down.
     */
    SHUTDOWN,
    /**
     * A building locked down.
     */
    LOCKDOWN,
    /**
     * A unit braced.
     */
    BRACE,
    /**
     * A siege unit set up.
     */
    SETUP,
    /**
     * A smog cleaner deployed.
     */
    SCRUB,
    /**
     * A tech or an upgrade level started.
     */
    RESEARCH,
    /**
     * A town hall ordered at a further base.
     */
    EXPANSION,
    /**
     * An attack started.
     */
    ATTACK,
    /**
     * A retreat started.
     */
    RETREAT,
    /**
     * A raid started.
     */
    HARASS,
    /**
     * A scout sent.
     */
    SCOUT,
    /**
     * A building packed to move.
     */
    RELOCATION,
    /**
     * A worker sent to repair.
     */
    REPAIR,
    /**
     * A worker sent to a wreck.
     */
    SALVAGE,
    /**
     * A unit told to fit another module.
     */
    MODULE,
    /**
     * A camp ordered.
     */
    CAMP,
    /**
     * A camp told to rise to its next level.
     */
    RAISE,
    /**
     * A building that makes smog ordered by an army unit.
     */
    SMUDGE,
    /**
     * An ability used.
     */
    CAST,
    /**
     * A wreck lifted by a transport.
     */
    LIFT,
    /**
     * Units carried by a transport and set down at the enemy.
     */
    DROP,
    /**
     * A damaged unit sent back to heal.
     */
    HEAL,
    /**
     * The army sent to an ally's structures that enemy army units attack.
     */
    HELP,
    /**
     * An attack started toward the army of an ally that is out in the field.
     */
    JOIN
}
