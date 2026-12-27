package org.fogofwarlabs.sc4j.smogfront.client.menu;

import org.fogofwarlabs.sc4j.engine.app.ClientScene;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.game.PlayerOutcome;
import org.fogofwarlabs.sc4j.smogfront.client.SmogfrontClient;
import org.fogofwarlabs.sc4j.smogfront.client.text.GameText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Returns from a game to the scene it was started from; the outcome screen has the one choice Continue.
 */
public final class StandardGameExit implements GameExit {
    private final @NotNull SmogfrontClient shared;
    private final @NotNull ClientScene scene;

    /**
     * Creates a {@link StandardGameExit} instance.
     *
     * @param shared the shared services of the game's scenes
     * @param scene  the scene the game returns to
     */
    public StandardGameExit(@NotNull SmogfrontClient shared, @NotNull ClientScene scene) {
        this.shared = shared;
        this.scene  = scene;
    }

    /**
     * @return the scene a game that is left, or that cannot be opened, returns to
     */
    @Override
    public @NotNull ClientScene getScene() {
        return this.scene;
    }


    /**
     * Hears that the game of a person was decided, once, in the frame that shows the last tick of the game.
     * <p>
     * Does nothing.
     *
     * @param game    the game
     * @param outcome the outcome of the team of the person at this machine
     */
    @Override
    public void onDecided(@NotNull Game game, @NotNull PlayerOutcome outcome) {
    }

    /**
     * Returns the choices of the outcome screen, after {@link #onDecided}.
     * <p>
     * The one choice is Continue, which returns to the scene.
     *
     * @param outcome the outcome of the team of the person at this machine, or {@code null} for an observer and for a game that ended without one
     * @return the choices from left to right, at least one; the last one is the default, the first one is taken with Escape
     */
    @Override
    public @NotNull List<@NotNull Choice> getChoices(@Nullable PlayerOutcome outcome) {
        return List.of(new Choice(GameText.OUTCOME_CONTINUE, () -> this.shared.getClient().getScenes().replace(this.scene)));
    }
}
