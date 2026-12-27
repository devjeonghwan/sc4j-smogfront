package org.fogofwarlabs.sc4j.smogfront.cheat;

/**
 * Lists the cheats of a game with one person ({@link CheatSystem}).
 */
public enum Cheat {
    /**
     * Gives the player an amount of alloy.
     */
    ALLOY,
    /**
     * Gives the player an amount of condensate.
     */
    CONDENSATE,
    /**
     * Shows the player the whole map, or ends that.
     */
    REVEAL,
    /**
     * Makes what the player builds, trains and researches ten times as fast, or ends that.
     */
    FAST,
    /**
     * Lifts the supply limit of the player, or sets it again.
     */
    NO_SUPPLY_LIMIT,
    /**
     * Lets the player win the game.
     */
    WIN,
    /**
     * Lets the player lose the game.
     */
    LOSE
}
