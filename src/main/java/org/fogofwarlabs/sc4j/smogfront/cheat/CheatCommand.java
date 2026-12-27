package org.fogofwarlabs.sc4j.smogfront.cheat;

import org.jetbrains.annotations.NotNull;

/**
 * Asks for a cheat for the player who issues the command ({@link CheatCommandType}).
 */
public final class CheatCommand {
    private final @NotNull Cheat cheat;
    private final int amount;

    /**
     * Creates a {@link CheatCommand} instance.
     *
     * @param cheat  the cheat
     * @param amount the amount of a cheat that gives resources, ignored by the other cheats
     */
    public CheatCommand(@NotNull Cheat cheat, int amount) {
        this.cheat  = cheat;
        this.amount = amount;
    }

    /**
     * @return the cheat
     */
    public @NotNull Cheat getCheat() {
        return this.cheat;
    }

    /**
     * @return the amount of a cheat that gives resources
     */
    public int getAmount() {
        return this.amount;
    }
}
