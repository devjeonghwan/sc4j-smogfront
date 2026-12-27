package org.fogofwarlabs.sc4j.smogfront.client.hud;

import org.fogofwarlabs.sc4j.engine.client.console.ConsoleCommand;
import org.fogofwarlabs.sc4j.engine.client.console.ConsoleCommandRegistry;
import org.fogofwarlabs.sc4j.smogfront.cheat.Cheat;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameTexts;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Gives the game's typed line its commands: the cheats {@code /alloy}, {@code /condensate}, {@code /reveal}, {@code /fast},
 * {@code /supply}, {@code /win} and {@code /lose}.
 * <p>
 * Each command hands its cheat to the game ({@link Cheats}) and replies with a short confirmation, or with the game's refusal. A cheat
 * that switches something replies with what it switched to.
 */
public final class GameCommands {
    private static final @NotNull String NO_SYNTAX = "";

    private static final int MAXIMUM_AMOUNT = 100_000;
    private static final int NO_AMOUNT = 0;

    /**
     * Runs the cheats in the game.
     */
    public interface Cheats {
        /**
         * Runs a cheat for the person.
         *
         * @param cheat  the cheat
         * @param amount the amount of a cheat that gives resources, else {@code 0}
         * @return {@code null} if the cheat ran, or the line that says why the game refuses it
         */
        @Nullable String run(@NotNull Cheat cheat, int amount);

        /**
         * Checks whether a cheat that switches something is on for the person.
         *
         * @param cheat the cheat
         * @return {@code true} if the cheat is on, {@code false} otherwise
         */
        boolean isOn(@NotNull Cheat cheat);
    }

    /**
     * Reads the amount of a command.
     *
     * @return the amount, or {@link #NO_AMOUNT} if the arguments are not one whole number from {@code 1} to {@value #MAXIMUM_AMOUNT}
     */
    private static int readAmount(@NotNull String @NotNull [] arguments) {
        if (arguments.length != 1) {
            return NO_AMOUNT;
        }

        try {
            int amount = Integer.parseInt(arguments[0]);

            return amount >= 1 && amount <= MAXIMUM_AMOUNT ? amount : NO_AMOUNT;
        } catch (NumberFormatException exception) {
            return NO_AMOUNT;
        }
    }


    private final @NotNull Cheats cheats;
    private final @NotNull GameTexts texts;

    /**
     * Creates a {@link GameCommands} instance.
     *
     * @param cheats the cheats of the game
     * @param texts  the game's texts
     */
    public GameCommands(@NotNull Cheats cheats, @NotNull GameTexts texts) {
        this.cheats = cheats;
        this.texts  = texts;
    }

    /**
     * Registers the cheat commands with their help in the current language; commands registered before are replaced.
     *
     * @param registry the commands of the typed line
     */
    public void register(@NotNull ConsoleCommandRegistry registry) {
        this.registerAmount(registry, Cheat.ALLOY, "/alloy", GameText.CHEAT_ALLOY, GameText.CHEAT_ALLOY_DONE);
        this.registerAmount(registry, Cheat.CONDENSATE, "/condensate", GameText.CHEAT_CONDENSATE, GameText.CHEAT_CONDENSATE_DONE);
        this.registerSwitch(registry, Cheat.REVEAL, "/reveal", GameText.CHEAT_REVEAL, GameText.CHEAT_REVEAL_ON, GameText.CHEAT_REVEAL_OFF);
        this.registerSwitch(registry, Cheat.FAST, "/fast", GameText.CHEAT_FAST, GameText.CHEAT_FAST_ON, GameText.CHEAT_FAST_OFF);
        this.registerSwitch(registry, Cheat.NO_SUPPLY_LIMIT, "/supply", GameText.CHEAT_SUPPLY, GameText.CHEAT_SUPPLY_ON, GameText.CHEAT_SUPPLY_OFF);
        this.registerSwitch(registry, Cheat.WIN, "/win", GameText.CHEAT_WIN, GameText.CHEAT_WIN_DONE, GameText.CHEAT_WIN_DONE);
        this.registerSwitch(registry, Cheat.LOSE, "/lose", GameText.CHEAT_LOSE, GameText.CHEAT_LOSE_DONE, GameText.CHEAT_LOSE_DONE);
    }

    /**
     * Registers the command of a cheat that gives an amount of a resource.
     */
    private void registerAmount(@NotNull ConsoleCommandRegistry registry, @NotNull Cheat cheat, @NotNull String name,
                                @NotNull GameText summary, @NotNull GameText confirmation) {
        String syntax = this.texts.get(GameText.CHEAT_AMOUNT_SYNTAX);
        String shownSummary = this.texts.get(summary);

        registry.register(ConsoleCommand.of(name, syntax, shownSummary).otherwise(syntax, shownSummary, arguments -> {
            int amount = readAmount(arguments);

            if (amount == NO_AMOUNT) {
                return this.texts.get(GameText.CHEAT_AMOUNT_REFUSAL);
            }

            String refusal = this.cheats.run(cheat, amount);

            return refusal != null ? refusal : this.texts.get(confirmation);
        }));
    }

    /**
     * Registers the command of a cheat without amount, which replies with what the cheat switched to.
     */
    private void registerSwitch(@NotNull ConsoleCommandRegistry registry, @NotNull Cheat cheat, @NotNull String name,
                                @NotNull GameText summary, @NotNull GameText switchedOn, @NotNull GameText switchedOff) {
        String shownSummary = this.texts.get(summary);

        registry.register(ConsoleCommand.of(name, NO_SYNTAX, shownSummary).whenEmpty(shownSummary, arguments -> {
            boolean on = this.cheats.isOn(cheat);
            String refusal = this.cheats.run(cheat, NO_AMOUNT);

            if (refusal != null) {
                return refusal;
            }

            return this.texts.get(on ? switchedOff : switchedOn);
        }));
    }
}
