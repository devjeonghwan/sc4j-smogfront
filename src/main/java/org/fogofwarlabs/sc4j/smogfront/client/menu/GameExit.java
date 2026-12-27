package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.engine.app.ClientScene;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.game.PlayerOutcome;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Tells what follows a game at this machine: the scene a game that is left returns to, and the choices of the outcome screen of a game that
 * ended ({@link OutcomeScene}).
 */
public interface GameExit {
    /**
     * Holds a choice of the outcome screen: the text of its button and what it does.
     */
    final class Choice {
        private final @NotNull GameText text;
        private final @NotNull Runnable action;

        /**
         * Creates a {@link Choice} instance.
         *
         * @param text   the text of the button
         * @param action what the button does, which changes to another scene
         */
        public Choice(@NotNull GameText text, @NotNull Runnable action) {
            this.text   = text;
            this.action = action;
        }

        /**
         * @return the text of the button
         */
        public @NotNull GameText getText() {
            return this.text;
        }


        /**
         * Does what the button does.
         */
        public void run() {
            this.action.run();
        }
    }

    /**
     * @return the scene a game that is left, or that cannot be opened, returns to
     */
    @NotNull ClientScene getScene();

    /**
     * Hears that the game of a person was decided, once, in the frame that shows the last tick of the game.
     *
     * @param game    the game
     * @param outcome the outcome of the team of the person at this machine
     */
    void onDecided(@NotNull Game game, @NotNull PlayerOutcome outcome);

    /**
     * Returns the choices of the outcome screen, after {@link #onDecided}.
     *
     * @param outcome the outcome of the team of the person at this machine, or {@code null} for an observer and for a game that ended without one
     * @return the choices from left to right, at least one; the last one is the default, the first one is taken with Escape
     */
    @NotNull List<@NotNull Choice> getChoices(@Nullable PlayerOutcome outcome);
}
