package org.fogofwarlabs.sc4j.smogfront.editor.item;

/**
 * Names the kinds of what stands on an edited map and can be selected.
 */
public enum ItemKind {
    /**
     * A preplaced unit of a player.
     */
    UNIT,
    /**
     * A preplaced map object of the neutral slot: a husk, a vent or a stack.
     */
    OBJECT,
    /**
     * A decal picture on the ground.
     */
    DECAL,
    /**
     * The start location of a player.
     */
    START,
    /**
     * A named rectangle the triggers refer to.
     */
    LOCATION
}
