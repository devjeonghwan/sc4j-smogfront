package org.fogofwarlabs.sc4j.smogfront.computer;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.game.GameOption;
import org.fogofwarlabs.sc4j.engine.game.GameOptions;
import org.jetbrains.annotations.NotNull;

/**
 * Holds the levels of the computer players of a game as one setup value: {@value #LEVEL_BITS} bits per player slot, the code of the slot's
 * level ({@link ComputerLevel#getCode()}). A setup without the value plays every computer slot at {@link ComputerLevel#NORMAL}.
 */
public final class ComputerLevelUtils {
    /**
     * The number of bits a slot's level takes in the setup value.
     */
    private static final int LEVEL_BITS = 2;
    /**
     * The mask of one slot's level in the setup value.
     */
    private static final int LEVEL_MASK = (1 << LEVEL_BITS) - 1;
    /**
     * The number of player slots the setup value holds a level for.
     */
    public static final int SLOT_LIMIT = Integer.SIZE / LEVEL_BITS;

    /**
     * The setup value with every slot at {@link ComputerLevel#NORMAL}.
     */
    public static final int DEFAULT = 0;

    /**
     * The game option of the levels of the computer slots.
     */
    public static final @NotNull GameOption<Integer> OPTION = GameOption.of("smogfront.computer-levels", Integer.class, DEFAULT);

    /**
     * Reads the level of a slot from the options of a game.
     *
     * @param options   the options of the game's setup
     * @param slotIndex the index of the player slot
     * @return the level of the slot, {@link ComputerLevel#NORMAL} for a slot the value holds no level for
     */
    public static @NotNull ComputerLevel getLevel(@NotNull GameOptions options, int slotIndex) {
        return getLevel(options.get(OPTION), slotIndex);
    }

    /**
     * Reads the level of a slot from a setup value.
     *
     * @param value     the setup value
     * @param slotIndex the index of the player slot
     * @return the level of the slot, {@link ComputerLevel#NORMAL} for a slot the value holds no level for
     */
    public static @NotNull ComputerLevel getLevel(int value, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= SLOT_LIMIT) {
            return ComputerLevel.NORMAL;
        }

        return ComputerLevel.ofCode((value >>> (slotIndex * LEVEL_BITS)) & LEVEL_MASK);
    }

    /**
     * Sets the level of a slot in a setup value.
     *
     * @param value     the setup value
     * @param slotIndex the index of the player slot, {@code 0} up to {@link #SLOT_LIMIT} exclusive
     * @param level     the level of the slot
     * @return the setup value with the level
     * @throws IllegalArgumentException if the value holds no level for the slot
     */
    public static int setLevel(int value, int slotIndex, @NotNull ComputerLevel level) {
        if (slotIndex < 0 || slotIndex >= SLOT_LIMIT) {
            throw Exceptions.newIllegalArgumentException("The computer levels hold no level for the player slot {0}.", slotIndex);
        }

        int shift = slotIndex * LEVEL_BITS;

        return (value & ~(LEVEL_MASK << shift)) | (level.getCode() << shift);
    }

    private ComputerLevelUtils() {
    }
}
