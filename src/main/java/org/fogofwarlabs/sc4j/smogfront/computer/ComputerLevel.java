package org.fogofwarlabs.sc4j.smogfront.computer;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Names the level of a computer player. The levels differ by how often the player decides, how well it chooses and which mistakes it makes; no
 * level gets resources, sight or orders a person does not have.
 */
public enum ComputerLevel {
    /**
     * Decides slowly, keeps few workers, trains one army unit type, attacks late and uses no ability.
     */
    EASY("easy", 1, 48, 18, 14, 50, 0, 220, 35, 8400, 2400, false, false, false, false, false, false),
    /**
     * Plays a whole game: expands, mixes its army, researches and uses the abilities of its faction.
     */
    NORMAL("normal", 0, 24, 22, 30, 20, 3, 130, 80, 0, 1500, true, true, true, false, false, false),
    /**
     * Decides quickly, scouts again and again, adapts its army to what it saw, focuses its fire and wastes nothing.
     */
    HARD("hard", 2, 8, 22, 30, 0, 5, 130, 80, 0, 900, true, true, true, true, false, true);

    /**
     * Finds the level of a name.
     *
     * @param name the name of the level, as a setup screen or a task option gives it
     * @return the level, or {@code null} if no level has the name
     */
    public static @Nullable ComputerLevel find(@NotNull String name) {
        for (ComputerLevel level : values()) {
            if (level.name.equals(name)) {
                return level;
            }
        }

        return null;
    }

    /**
     * Finds the level of a setup code.
     *
     * @param code the code of the level in the setup value
     * @return the level, {@link #NORMAL} for a code no level has
     */
    public static @NotNull ComputerLevel ofCode(int code) {
        for (ComputerLevel level : values()) {
            if (level.code == code) {
                return level;
            }
        }

        return NORMAL;
    }

    private final @NotNull String name;
    private final int code;

    private final int decisionInterval;
    private final int workersPerHusk;
    private final int workerLimit;
    private final int hesitation;
    private final int supplyMargin;

    private final int attackPercent;
    private final int retreatPercent;
    private final int firstAttackTick;
    private final int scoutTick;

    private final boolean expanding;
    private final boolean mixing;
    private final boolean skilled;
    private final boolean adapting;
    private final boolean harassing;
    private final boolean focusing;

    ComputerLevel(@NotNull String name, int code, int decisionInterval, int workersPerHusk, int workerLimit, int hesitation, int supplyMargin,
                  int attackPercent, int retreatPercent, int firstAttackTick, int scoutTick, boolean expanding, boolean mixing, boolean skilled,
                  boolean adapting, boolean harassing, boolean focusing) {
        this.name = name;
        this.code = code;

        this.decisionInterval = decisionInterval;
        this.workersPerHusk   = workersPerHusk;
        this.workerLimit      = workerLimit;
        this.hesitation       = hesitation;
        this.supplyMargin     = supplyMargin;

        this.attackPercent   = attackPercent;
        this.retreatPercent  = retreatPercent;
        this.firstAttackTick = firstAttackTick;
        this.scoutTick       = scoutTick;

        this.expanding = expanding;
        this.mixing    = mixing;
        this.skilled   = skilled;
        this.adapting  = adapting;
        this.harassing = harassing;
        this.focusing  = focusing;
    }

    /**
     * @return the name of the level, as a setup screen shows and a task option takes it
     */
    public @NotNull String getName() {
        return this.name;
    }

    /**
     * @return the code of the level in the setup value, {@code 0} for {@link #NORMAL}
     */
    public int getCode() {
        return this.code;
    }

    /**
     * @return the number of ticks between two decisions
     */
    public int getDecisionInterval() {
        return this.decisionInterval;
    }

    /**
     * @return the number of workers the level keeps per resource container of a base, in tenths
     */
    public int getWorkersPerHusk() {
        return this.workersPerHusk;
    }

    /**
     * @return the largest number of workers the level keeps
     */
    public int getWorkerLimit() {
        return this.workerLimit;
    }

    /**
     * @return the chance that the level lets a free producer or a due building wait for the next decision, in percent
     */
    public int getHesitation() {
        return this.hesitation;
    }

    /**
     * @return the free supply the level keeps ahead of its producers, {@code 0} for a level that adds supply only when it has none left
     */
    public int getSupplyMargin() {
        return this.supplyMargin;
    }

    /**
     * @return the share of the estimated enemy strength its army must have before the level attacks, in percent
     */
    public int getAttackPercent() {
        return this.attackPercent;
    }

    /**
     * @return the share of the enemy strength in a fight below which the level retreats, in percent
     */
    public int getRetreatPercent() {
        return this.retreatPercent;
    }

    /**
     * @return the first tick at which the level attacks
     */
    public int getFirstAttackTick() {
        return this.firstAttackTick;
    }

    /**
     * @return the tick at which the level sends its first scout
     */
    public int getScoutTick() {
        return this.scoutTick;
    }

    /**
     * @return {@code true} if the level takes further bases, {@code false} otherwise
     */
    public boolean isExpanding() {
        return this.expanding;
    }

    /**
     * @return {@code true} if the level trains a mixed army, {@code false} if it trains one unit type
     */
    public boolean isMixing() {
        return this.mixing;
    }

    /**
     * @return {@code true} if the level scouts, researches and uses the abilities of its faction, {@code false} otherwise
     */
    public boolean isSkilled() {
        return this.skilled;
    }

    /**
     * @return {@code true} if the level scouts repeatedly and adapts its army to the enemy it saw, {@code false} otherwise
     */
    public boolean isAdapting() {
        return this.adapting;
    }

    /**
     * @return {@code true} if the level sends raids against workers and outposts, {@code false} otherwise
     */
    public boolean isHarassing() {
        return this.harassing;
    }

    /**
     * @return {@code true} if the army units of the level attack the weakest enemy unit near them, {@code false} otherwise
     */
    public boolean isFocusing() {
        return this.focusing;
    }
}
