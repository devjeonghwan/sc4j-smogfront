package org.fogofwarlabs.sc4j.smogfront.trigger.map;

import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.jetbrains.annotations.NotNull;

/**
 * Holds a named unit of a custom map: a unit the map places at the start of the game, with a name that triggers refer to, its health in
 * percent and whether it takes no damage.
 */
public final class NamedUnit {
    /**
     * The health of a unit at full hit points, in percent.
     */
    public static final int FULL_HEALTH = 100;

    private final @NotNull String name;
    private final @NotNull UnitType type;
    private final int slotIndex;

    private final int x;
    private final int y;

    private final int health;
    private final boolean invincible;

    /**
     * Creates a {@link NamedUnit} instance.
     *
     * @param name       the name of the unit in the map file
     * @param type       the type of the unit
     * @param slotIndex  the slot index of the owner
     * @param x          the x position in world units
     * @param y          the y position in world units
     * @param health     the health at the start in percent, {@code 1} to {@value #FULL_HEALTH}
     * @param invincible whether the unit takes no damage at the start
     */
    public NamedUnit(@NotNull String name, @NotNull UnitType type, int slotIndex, int x, int y, int health, boolean invincible) {
        this.name      = name;
        this.type      = type;
        this.slotIndex = slotIndex;

        this.x = x;
        this.y = y;

        this.health     = Math.clamp(health, 1, FULL_HEALTH);
        this.invincible = invincible;
    }

    /**
     * @return the name of the unit in the map file
     */
    public @NotNull String getName() {
        return this.name;
    }

    /**
     * @return the type of the unit
     */
    public @NotNull UnitType getType() {
        return this.type;
    }

    /**
     * @return the slot index of the owner
     */
    public int getSlotIndex() {
        return this.slotIndex;
    }

    /**
     * @return the x position in world units
     */
    public int getX() {
        return this.x;
    }

    /**
     * @return the y position in world units
     */
    public int getY() {
        return this.y;
    }

    /**
     * @return the health at the start in percent
     */
    public int getHealth() {
        return this.health;
    }

    /**
     * @return {@code true} if the unit takes no damage at the start, {@code false} otherwise
     */
    public boolean isInvincible() {
        return this.invincible;
    }

    /**
     * @return the name of the unit, for diagnostics
     */
    @Override
    public @NotNull String toString() {
        return this.name;
    }
}
