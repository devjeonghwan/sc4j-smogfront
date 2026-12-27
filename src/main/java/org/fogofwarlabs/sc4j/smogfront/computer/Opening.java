package org.fogofwarlabs.sc4j.smogfront.computer;

import org.fogofwarlabs.sc4j.smogfront.computer.kit.ArmyRole;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Describes how a computer player opens a game: how many basic producers it builds before it takes condensate, whether it takes a second
 * base early, how strong its army is before the first attack, and the weights of the army roles it trains. The controller draws one opening
 * per game from the game's random source.
 */
public final class Opening {
    /**
     * The openings, for either faction: early pressure, early tier 2 and early second base.
     */
    public static final @NotNull List<@NotNull Opening> OPENINGS = List.of(new Opening(2, false, 450, 3, 6, 2, 2, 1),
                                                                           new Opening(1, false, 800, 1, 3, 4, 4, 2),
                                                                           new Opening(1, true, 1000, 2, 4, 3, 3, 2));

    private final int producers;
    private final boolean expandingEarly;
    private final int attackStrength;

    private final int @NotNull [] weights;

    private Opening(int producers, boolean expandingEarly, int attackStrength, int raider, int line, int tank, int support, int siege) {
        this.producers      = producers;
        this.expandingEarly = expandingEarly;
        this.attackStrength = attackStrength;

        this.weights = new int[ArmyRole.values().length];

        this.weights[ArmyRole.RAIDER.ordinal()]  = raider;
        this.weights[ArmyRole.LINE.ordinal()]    = line;
        this.weights[ArmyRole.TANK.ordinal()]    = tank;
        this.weights[ArmyRole.SUPPORT.ordinal()] = support;
        this.weights[ArmyRole.SIEGE.ordinal()]   = siege;
    }

    /**
     * @return the number of basic producers built before the first income building for condensate
     */
    public int getProducers() {
        return this.producers;
    }

    /**
     * @return {@code true} if the second base is taken right after the first producer, {@code false} if it waits for the first base to fill
     */
    public boolean isExpandingEarly() {
        return this.expandingEarly;
    }

    /**
     * @return the strength the army has at least before the first attack
     */
    public int getAttackStrength() {
        return this.attackStrength;
    }

    /**
     * Returns the weight of an army role in the army the opening trains.
     *
     * @param role the role
     * @return the weight, {@code 0} for a role the opening does not train by weight
     */
    public int getWeight(@NotNull ArmyRole role) {
        return this.weights[role.ordinal()];
    }
}
