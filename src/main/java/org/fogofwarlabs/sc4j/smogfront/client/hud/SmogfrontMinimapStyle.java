package org.fogofwarlabs.sc4j.smogfront.client.hud;

import org.fogofwarlabs.sc4j.engine.client.hud.MinimapStyle;
import org.fogofwarlabs.sc4j.engine.client.hud.StandardMinimapStyle;
import org.fogofwarlabs.sc4j.engine.client.view.GameView;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.game.ControllerKind;
import org.fogofwarlabs.sc4j.engine.player.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Gives the minimap its colours: the dots of the players' units in their team colours and those of the neutral units, the Husks, Vents and
 * Stacks, in {@link #NEUTRAL_COLOR}, whatever colour the slot of the neutral player has; fog, camera outline and pings as
 * {@link StandardMinimapStyle} gives them.
 */
public final class SmogfrontMinimapStyle implements MinimapStyle {
    /**
     * The colour of the dot of a neutral unit, packed {@code 0xRRGGBBAA}.
     */
    public static final int NEUTRAL_COLOR = 0xE8C07AFF;

    private final @NotNull StandardMinimapStyle standard;

    /**
     * Creates a {@link SmogfrontMinimapStyle} instance.
     */
    public SmogfrontMinimapStyle() {
        this.standard = new StandardMinimapStyle();
    }


    /**
     * Reads the colour of a unit's dot: {@link #NEUTRAL_COLOR} for a unit of a neutral player, else the owner's team colour, opaque.
     *
     * @param view  the game view
     * @param unit  the unit
     * @param owner the unit's owner
     * @return the packed colour
     */
    @Override
    public int getUnitColor(@NotNull GameView view, @NotNull Unit unit, @NotNull Player owner) {
        if (view.getPlayerView(owner).getControllerKind() == ControllerKind.NEUTRAL) {
            return NEUTRAL_COLOR;
        }

        return this.standard.getUnitColor(view, unit, owner);
    }

    /**
     * Reads the colour of a tile the local player does not see, as {@link StandardMinimapStyle} does.
     *
     * @param explored whether the player has explored the tile
     * @return the packed colour
     */
    @Override
    public int getFogColor(boolean explored) {
        return this.standard.getFogColor(explored);
    }

    /**
     * @return the packed colour of the camera's outline, as {@link StandardMinimapStyle} gives it
     */
    @Override
    public int getCameraColor() {
        return this.standard.getCameraColor();
    }

    /**
     * Reads the side length of a ping's square at a frame, as {@link StandardMinimapStyle} does.
     *
     * @param frame      the ping's frame from {@code 0}
     * @param frameCount the number of frames a ping shows
     * @return the side length in minimap pixels
     */
    @Override
    public float getPingSize(int frame, int frameCount) {
        return this.standard.getPingSize(frame, frameCount);
    }
}
