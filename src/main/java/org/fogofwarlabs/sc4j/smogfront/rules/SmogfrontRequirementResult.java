package org.fogofwarlabs.sc4j.smogfront.rules;

import org.fogofwarlabs.sc4j.engine.rules.requirement.RequirementResult;

/**
 * Lists the results of the requirement checks that are the game's own ({@link SmogfrontRequirements}).
 */
public enum SmogfrontRequirementResult implements RequirementResult {
    /**
     * The unit would take the player's used supply over the supply limit of the game; the player may meet it later with less supply used.
     */
    SUPPLY_LIMIT,
    /**
     * The camp keeps as many members as its band size, with those it trains; it may train again when a member is lost.
     */
    BAND_FULL;

    /**
     * @return {@code true} if the requirement is met, {@code false} otherwise
     */
    @Override
    public boolean isMet() {
        return false;
    }
}
