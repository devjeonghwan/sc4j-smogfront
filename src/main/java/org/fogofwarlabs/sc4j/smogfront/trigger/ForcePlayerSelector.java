package org.fogofwarlabs.sc4j.smogfront.trigger;

import org.fogofwarlabs.sc4j.engine.game.PlayerSlot;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.fogofwarlabs.sc4j.engine.trigger.PlayerSelector;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerContext;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.CustomMapData;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapForce;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapPlayer;
import org.jetbrains.annotations.NotNull;

/**
 * Selects every player of a force of the custom map ({@link MapForce}). It selects nobody in a game whose map has no force of the number.
 */
public final class ForcePlayerSelector implements PlayerSelector {
    private final int forceNumber;

    /**
     * Creates a {@link ForcePlayerSelector} instance.
     *
     * @param forceNumber the number of the force, from {@code 1}
     */
    public ForcePlayerSelector(int forceNumber) {
        this.forceNumber = forceNumber;
    }

    /**
     * @return the number of the force, from {@code 1}
     */
    public int getForceNumber() {
        return this.forceNumber;
    }


    /**
     * Checks whether the selector names a player.
     *
     * @param context the context of the evaluation
     * @param player  the player of the game
     * @return {@code true} if the player belongs to the force, {@code false} otherwise
     */
    @Override
    public boolean selects(@NotNull TriggerContext context, @NotNull Player player) {
        CustomMapData data = CustomMapUtils.findData(context.getGame());
        PlayerSlot slot = context.getGame().findSlot(player);
        MapPlayer mapPlayer = data != null && slot != null ? data.findPlayer(slot.getSlotIndex()) : null;
        MapForce force = mapPlayer != null ? mapPlayer.getForce() : null;

        return force != null && force.getNumber() == this.forceNumber;
    }
}
