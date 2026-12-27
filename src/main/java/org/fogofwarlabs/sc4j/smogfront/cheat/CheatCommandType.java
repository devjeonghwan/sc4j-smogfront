package org.fogofwarlabs.sc4j.smogfront.cheat;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.command.CommandInput;
import org.fogofwarlabs.sc4j.engine.command.CommandOutput;
import org.fogofwarlabs.sc4j.engine.command.CommandType;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * Reads, writes and executes the command that asks for a cheat. The command goes through the command stream of the game like every other
 * command, so that a replay holds the cheats of its game.
 * <p>
 * The payload is the cheat as one byte and the amount as four bytes. Executing a command applies the cheat for the issuing player
 * ({@link CheatSystem#apply}), which does nothing in a game with more than one person.
 */
public final class CheatCommandType implements CommandType<CheatCommand> {
    private static final @NotNull Cheat @NotNull [] CHEATS = Cheat.values();

    private final int id;

    /**
     * Creates a {@link CheatCommandType} instance.
     *
     * @param id the id of the type in the mod's command stream
     * @throws IllegalArgumentException if the id is negative
     */
    public CheatCommandType(int id) {
        if (id < 0) {
            throw Exceptions.newIllegalArgumentException("Invalid command id: {0}", id);
        }

        this.id = id;
    }

    /**
     * @return the id of the type in the mod's command stream, {@code 0} or more
     */
    @Override
    public int getId() {
        return this.id;
    }


    /**
     * Creates the command that asks for a cheat.
     *
     * @param cheat  the cheat
     * @param amount the amount of a cheat that gives resources, ignored by the other cheats
     * @return the command
     */
    public @NotNull CheatCommand create(@NotNull Cheat cheat, int amount) {
        return new CheatCommand(cheat, amount);
    }

    /**
     * Reads a command from its encoded payload.
     *
     * @param input the payload of one command, positioned at its first byte
     * @return the command
     * @throws IOException if the payload is not a well-formed command of this type
     */
    @Override
    public @NotNull CheatCommand read(@NotNull CommandInput input) throws IOException {
        int cheat = input.readUnsignedByte();
        int amount = input.readInt();

        if (cheat >= CHEATS.length) {
            throw Exceptions.newIOException("The command names no cheat: {0}", cheat);
        }

        return new CheatCommand(CHEATS[cheat], amount);
    }

    /**
     * Writes the encoded payload of a command.
     *
     * @param command the command
     * @param output  the output the payload is appended to
     */
    @Override
    public void write(@NotNull CheatCommand command, @NotNull CommandOutput output) {
        output.writeByte(command.getCheat().ordinal())
              .writeInt(command.getAmount());
    }

    /**
     * Applies a command of a player to the game.
     * <p>
     * Applies the cheat for the player ({@link CheatSystem#apply}).
     *
     * @param game    the game
     * @param player  the issuing player
     * @param command the command
     */
    @Override
    public void execute(@NotNull Game game, @NotNull Player player, @NotNull CheatCommand command) {
        game.getSystem(CheatSystem.KEY).apply(player, command.getCheat(), command.getAmount());
    }
}
