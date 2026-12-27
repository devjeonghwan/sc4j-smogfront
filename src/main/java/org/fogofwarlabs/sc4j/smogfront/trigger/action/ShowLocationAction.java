package org.fogofwarlabs.sc4j.smogfront.trigger.action;

import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.map.WorldRegion;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.PlayerSelector;
import org.fogofwarlabs.sc4j.engine.trigger.RunningTrigger;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerAction;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.trigger.TriggerPresentation;
import org.jetbrains.annotations.NotNull;

/**
 * Shows the centre of a location to every player of a group: centres the camera on it or pings it on the minimap.
 */
public final class ShowLocationAction implements TriggerAction {
    private final @NotNull PlayerSelector player;
    private final @NotNull WorldRegion region;
    private final boolean ping;

    /**
     * Creates a {@link ShowLocationAction} instance.
     *
     * @param player the players who are shown the location
     * @param region the location
     * @param ping   {@code true} to ping the minimap, {@code false} to centre the camera
     */
    public ShowLocationAction(@NotNull PlayerSelector player, @NotNull WorldRegion region, boolean ping) {
        this.player = player;
        this.region = region;
        this.ping   = ping;
    }

    /**
     * @return the players who are shown the location
     */
    public @NotNull PlayerSelector getPlayer() {
        return this.player;
    }

    /**
     * @return the location
     */
    public @NotNull WorldRegion getRegion() {
        return this.region;
    }

    /**
     * @return {@code true} if the action pings the minimap, {@code false} if it centres the camera
     */
    public boolean isPing() {
        return this.ping;
    }


    /**
     * Runs the action for the player whose triggers run.
     *
     * @param context the context of the evaluation
     * @param trigger the running trigger
     * @return {@code true}: the action finishes at once
     */
    @Override
    public boolean execute(@NotNull TriggerContext context, @NotNull RunningTrigger trigger) {
        Game game = context.getGame();
        TriggerPresentation presentation = game.getSystem(TriggerPresentation.KEY);
        WorldRegion current = context.resolveRegion(this.region);

        for (int index = 0; index < game.getPlayerCount(); index++) {
            Player player = game.getPlayer(index);

            if (!this.player.selects(context, player)) {
                continue;
            }

            if (this.ping) {
                presentation.pingMinimap(player, current.getCenterX(), current.getCenterY());
            } else {
                presentation.centerView(player, current.getCenterX(), current.getCenterY());
            }
        }

        return true;
    }
}
