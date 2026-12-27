package org.fogofwarlabs.sc4j.smogfront.client;

import org.fogofwarlabs.sc4j.engine.client.view.StandardGameView;
import org.fogofwarlabs.sc4j.engine.client.view.UnitView;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads a running game for the client as the engine's view does, except that a position near a unit picks the unit.
 */
public final class SmogfrontGameView extends StandardGameView {
    /**
     * The world units by which the bounds of a unit grow on every side to pick the unit at a position no unit holds.
     */
    public static final int PICK_MARGIN = 8;
    /**
     * The world units by which the bounds of a unit grow upwards beyond the margin to pick the unit.
     */
    public static final int PICK_RISE = 12;

    private final @NotNull List<@NotNull Unit> nearUnits;

    /**
     * Creates a {@link SmogfrontGameView} instance with the settings of a builder.
     *
     * @param builder the builder of the engine's view
     * @throws IllegalStateException if the game has no map
     */
    public SmogfrontGameView(@NotNull Builder builder) {
        super(builder);

        this.nearUnits = new ArrayList<>();
    }

    /**
     * Finds the placed unit whose bounds hold a world position and whose bottom edge is lowest, the first in pool order among equals.
     * <p>
     * A position no unit holds finds the placed unit nearest to it whose bounds, grown by {@value #PICK_MARGIN} world units on every side and
     * {@value #PICK_RISE} more upwards, hold it, the first in the order of {@link #findUnits} among equals: the collision box of a unit covers
     * only its solid core, the body drawn around it is picked as well.
     *
     * @param x the world x
     * @param y the world y
     * @return the unit, or {@code null} if no unit holds the position
     */
    @Override
    public @Nullable Unit findUnitAt(int x, int y) {
        Unit unit = super.findUnitAt(x, y);

        return unit != null ? unit : this.findUnitNear(x, y);
    }

    private @Nullable Unit findUnitNear(int x, int y) {
        Unit nearest = null;
        int nearestGap = Integer.MAX_VALUE;

        this.nearUnits.clear();
        this.findUnits(x - PICK_MARGIN, y - PICK_MARGIN, x + PICK_MARGIN, y + PICK_MARGIN + PICK_RISE, this.nearUnits);

        for (Unit unit : this.nearUnits) {
            UnitView shown = this.getUnitView(unit);
            int gapX = Math.max(0, Math.max(shown.getLeft() - x, x - shown.getRight()));
            int gapY = Math.max(0, Math.max(shown.getTop() - y, y - shown.getBottom()));
            int gap = Math.max(gapX, gapY);

            if (shown.isPlaced() && gap < nearestGap) {
                nearest    = unit;
                nearestGap = gap;
            }
        }

        this.nearUnits.clear();

        return nearest;
    }
}
