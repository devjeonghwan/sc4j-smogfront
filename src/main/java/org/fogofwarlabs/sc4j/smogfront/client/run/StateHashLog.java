package org.fogofwarlabs.sc4j.smogfront.client.run;

import org.fogofwarlabs.sc4j.base.log.Logger;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.simulation.TickListener;
import org.jetbrains.annotations.NotNull;

/**
 * Writes the shared state hash of a running game to the log every {@value #INTERVAL} ticks and when the game ends, so that the logs of two
 * machines, or of a game and its replay, can be compared. The listener only reads the game.
 */
public final class StateHashLog implements TickListener {
    /**
     * The ticks between two logged state hashes.
     */
    public static final int INTERVAL = 500;

    private static final @NotNull Logger LOGGER = Logger.of(StateHashLog.class);

    private final @NotNull String label;

    /**
     * Creates a {@link StateHashLog} instance.
     *
     * @param label the word the logged lines start with, which tells a game from a replay
     */
    public StateHashLog(@NotNull String label) {
        this.label = label;
    }

    /**
     * Called after a tick ran, for the first time or again after a restore.
     * <p>
     * Logs the state hash after every {@value #INTERVAL}th tick.
     *
     * @param game the game in its state after the tick
     * @param tick the tick, {@code 0} for the first
     */
    @Override
    public void onTick(@NotNull Game game, int tick) {
        if ((tick + 1) % INTERVAL == 0) {
            LOGGER.info("{0}: after tick {1} state hash {2}", this.label, Integer.toString(tick), Long.toHexString(game.computeSharedStateHash()));
        }
    }

    /**
     * Logs the state hash of a game that ended.
     *
     * @param game the game in its last state
     */
    public void logEnd(@NotNull Game game) {
        LOGGER.info("{0}: ended before tick {1} state hash {2}", this.label, Integer.toString(game.getTick()),
                    Long.toHexString(game.computeSharedStateHash()));
    }

    /**
     * Logs the state hash of a played back game that ended and the number of its recorded state hashes the playback did not match.
     *
     * @param game       the game in its last state
     * @param mismatches the number of recorded state hashes the playback did not match
     */
    public void logEnd(@NotNull Game game, int mismatches) {
        this.logEnd(game);

        LOGGER.info("{0}: {1} recorded state hashes not matched", this.label, Integer.toString(mismatches));
    }
}
