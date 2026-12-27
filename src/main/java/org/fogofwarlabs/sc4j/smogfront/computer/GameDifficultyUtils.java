package org.fogofwarlabs.sc4j.smogfront.computer;

import org.fogofwarlabs.sc4j.engine.game.GameOption;
import org.fogofwarlabs.sc4j.engine.game.GameOptions;
import org.jetbrains.annotations.NotNull;

/**
 * Holds the difficulty of a game as one setup value, the code of a {@link ComputerLevel}: what a person chose for a whole mission, which the
 * triggers of a map read. The levels of the single computer players are {@link ComputerLevelUtils}. A setup without the value is
 * {@link ComputerLevel#NORMAL}.
 */
public final class GameDifficultyUtils {
    /**
     * The game option of the difficulty.
     */
    public static final @NotNull GameOption<Integer> OPTION = GameOption.of("smogfront.difficulty", Integer.class, ComputerLevel.NORMAL.getCode());

    /**
     * Reads the difficulty from the options of a game.
     *
     * @param options the options of the game's setup
     * @return the difficulty
     */
    public static @NotNull ComputerLevel get(@NotNull GameOptions options) {
        return ComputerLevel.ofCode(options.get(OPTION));
    }

    private GameDifficultyUtils() {
    }
}
