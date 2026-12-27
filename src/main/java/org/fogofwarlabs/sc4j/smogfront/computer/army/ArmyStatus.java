package org.fogofwarlabs.sc4j.smogfront.computer.army;

import org.fogofwarlabs.sc4j.engine.state.StateHash;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotReader;
import org.fogofwarlabs.sc4j.engine.state.snapshot.StateSnapshotWriter;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

/**
 * Holds what the parts of a computer player share about its army: the stance and target the army part chose, the place and strength of the
 * army, the rally place, the threat the defence part found at the bases and at the structures of the allies, and the last fight of the army
 * in smog.
 */
public final class ArmyStatus {
    /**
     * The stance of an army that waits at its rally place and defends the bases.
     */
    public static final int GATHER = 0;
    /**
     * The stance of an army that goes to its target and fights.
     */
    public static final int ATTACK = 1;
    /**
     * The stance of an army that goes back to its rally place without fighting.
     */
    public static final int RETREAT = 2;

    private int stance;
    private int stanceTick;
    private int targetX;
    private int targetY;

    private int threatTick;
    private int raidCount;
    private int smogFightTick;
    private int ambushTick;

    private int centerX;
    private int centerY;
    private int strength;
    private int count;

    private int rallyX;
    private int rallyY;

    private int threatX;
    private int threatY;
    private int threatStrength;

    private int allyThreatX;
    private int allyThreatY;
    private int allyThreatStrength;

    /**
     * Creates an {@link ArmyStatus} instance of an army that gathers and saw no threat.
     */
    public ArmyStatus() {
        this.stance     = GATHER;
        this.stanceTick = 0;
        this.targetX    = 0;
        this.targetY    = 0;

        this.threatTick    = -1;
        this.raidCount     = 0;
        this.smogFightTick = -1;
        this.ambushTick    = -1;

        this.centerX  = 0;
        this.centerY  = 0;
        this.strength = 0;
        this.count    = 0;

        this.rallyX = 0;
        this.rallyY = 0;

        this.threatX        = 0;
        this.threatY        = 0;
        this.threatStrength = 0;

        this.allyThreatX        = 0;
        this.allyThreatY        = 0;
        this.allyThreatStrength = 0;
    }

    /**
     * @return the stance of the army: {@link #GATHER}, {@link #ATTACK} or {@link #RETREAT}
     */
    public int getStance() {
        return this.stance;
    }

    /**
     * @return the tick at which the army took its stance
     */
    public int getStanceTick() {
        return this.stanceTick;
    }

    /**
     * @return the x coordinate of the target of an attacking army
     */
    public int getTargetX() {
        return this.targetX;
    }

    /**
     * @return the y coordinate of the target of an attacking army
     */
    public int getTargetY() {
        return this.targetY;
    }

    /**
     * @return the number of times enemy army units came to a base
     */
    public int getRaidCount() {
        return this.raidCount;
    }

    /**
     * @return the last tick at which the army fought in smog, {@code -1} before the first
     */
    public int getSmogFightTick() {
        return this.smogFightTick;
    }

    /**
     * @return the last tick at which the army lost strength in smog to an enemy it did not see, {@code -1} before the first
     */
    public int getAmbushTick() {
        return this.ambushTick;
    }

    /**
     * @return {@code true} if enemy army units stand at a base at this decision, {@code false} otherwise
     */
    public boolean isThreatened() {
        return this.threatStrength > 0;
    }

    /**
     * @return {@code true} if the enemy army units at the bases are stronger than the army, {@code false} otherwise
     */
    public boolean isOverrun() {
        return this.threatStrength > this.strength;
    }

    /**
     * @return the x coordinate of the middle of the enemy army units at the bases
     */
    public int getThreatX() {
        return this.threatX;
    }

    /**
     * @return the y coordinate of the middle of the enemy army units at the bases
     */
    public int getThreatY() {
        return this.threatY;
    }

    /**
     * @return the strength of the enemy army units at the bases, {@code 0} without threat
     */
    public int getThreatStrength() {
        return this.threatStrength;
    }

    /**
     * @return {@code true} if enemy army units stand at a structure of an ally at this decision, {@code false} otherwise
     */
    public boolean isAllyThreatened() {
        return this.allyThreatStrength > 0;
    }

    /**
     * @return the x coordinate of the middle of the enemy army units at the structures of the allies
     */
    public int getAllyThreatX() {
        return this.allyThreatX;
    }

    /**
     * @return the y coordinate of the middle of the enemy army units at the structures of the allies
     */
    public int getAllyThreatY() {
        return this.allyThreatY;
    }

    /**
     * @return the x coordinate of the middle of the army's main body
     */
    public int getCenterX() {
        return this.centerX;
    }

    /**
     * @return the y coordinate of the middle of the army's main body
     */
    public int getCenterY() {
        return this.centerY;
    }

    /**
     * @return the strength of the army: the value of its units by their hit points
     */
    public int getStrength() {
        return this.strength;
    }

    /**
     * @return the number of units of the army
     */
    public int getCount() {
        return this.count;
    }

    /**
     * @return the x coordinate of the rally place
     */
    public int getRallyX() {
        return this.rallyX;
    }

    /**
     * @return the y coordinate of the rally place
     */
    public int getRallyY() {
        return this.rallyY;
    }

    /**
     * Sets the stance of the army.
     *
     * @param stance the stance: {@link #GATHER}, {@link #ATTACK} or {@link #RETREAT}
     * @param tick   the tick at which the army takes the stance
     */
    public void setStance(int stance, int tick) {
        this.stance     = stance;
        this.stanceTick = tick;
    }

    /**
     * Sets the target of an attacking army.
     *
     * @param x the x coordinate of the target
     * @param y the y coordinate of the target
     */
    public void setTarget(int x, int y) {
        this.targetX = x;
        this.targetY = y;
    }

    /**
     * Sets the threat at the bases at this decision.
     *
     * @param x        the x coordinate of the middle of the enemy army units
     * @param y        the y coordinate of the middle of the enemy army units
     * @param strength the strength of the enemy army units, {@code 0} without threat
     * @param tick     the tick of the decision
     * @param quiet    the number of ticks without threat after which a new threat counts as a further raid
     */
    public void setThreat(int x, int y, int strength, int tick, int quiet) {
        this.threatX        = x;
        this.threatY        = y;
        this.threatStrength = strength;

        if (strength > 0) {
            if (this.threatTick < 0 || tick - this.threatTick > quiet) {
                this.raidCount++;
            }

            this.threatTick = tick;
        }
    }

    /**
     * Sets the threat at the structures of the allies at this decision.
     *
     * @param x        the x coordinate of the middle of the enemy army units
     * @param y        the y coordinate of the middle of the enemy army units
     * @param strength the strength of the enemy army units, {@code 0} without threat
     */
    public void setAllyThreat(int x, int y, int strength) {
        this.allyThreatX        = x;
        this.allyThreatY        = y;
        this.allyThreatStrength = strength;
    }

    /**
     * Notes that the army fights in smog at a tick.
     *
     * @param tick the tick of the decision
     */
    public void noteSmogFight(int tick) {
        this.smogFightTick = tick;
    }

    /**
     * Notes that the army lost strength in smog to an enemy it did not see at a tick.
     *
     * @param tick the tick of the decision
     */
    public void noteAmbush(int tick) {
        this.ambushTick = tick;
    }

    /**
     * Sets the place and the strength of the army at this decision.
     *
     * @param x        the x coordinate of the middle of the main body
     * @param y        the y coordinate of the middle of the main body
     * @param strength the strength of the army
     * @param count    the number of units of the army
     */
    public void setBody(int x, int y, int strength, int count) {
        this.centerX  = x;
        this.centerY  = y;
        this.strength = strength;
        this.count    = count;
    }

    /**
     * Sets the rally place.
     *
     * @param x the x coordinate of the rally place
     * @param y the y coordinate of the rally place
     */
    public void setRally(int x, int y) {
        this.rallyX = x;
        this.rallyY = y;
    }

    /**
     * Mixes the values kept between decisions into the hash.
     *
     * @param hash the hash being computed
     */
    public void contributeStateHash(@NotNull StateHash hash) {
        hash.mix(this.stance).mix(this.stanceTick).mix(this.targetX).mix(this.targetY).mix(this.threatTick).mix(this.raidCount)
            .mix(this.smogFightTick).mix(this.ambushTick).mix(this.centerX).mix(this.centerY).mix(this.strength).mix(this.count)
            .mix(this.rallyX).mix(this.rallyY);
    }

    /**
     * Writes the values kept between decisions.
     *
     * @param writer the writer of the snapshot
     */
    public void writeSnapshot(@NotNull StateSnapshotWriter writer) {
        writer.writeInt(this.stance);
        writer.writeInt(this.stanceTick);
        writer.writeInt(this.targetX);
        writer.writeInt(this.targetY);

        writer.writeInt(this.threatTick);
        writer.writeInt(this.raidCount);
        writer.writeInt(this.smogFightTick);
        writer.writeInt(this.ambushTick);

        writer.writeInt(this.centerX);
        writer.writeInt(this.centerY);
        writer.writeInt(this.strength);
        writer.writeInt(this.count);

        writer.writeInt(this.rallyX);
        writer.writeInt(this.rallyY);
    }

    /**
     * Reads the values kept between decisions back.
     *
     * @param reader the reader of the snapshot
     * @throws IOException if the snapshot ends early
     */
    public void readSnapshot(@NotNull StateSnapshotReader reader) throws IOException {
        this.stance     = reader.readInt();
        this.stanceTick = reader.readInt();
        this.targetX    = reader.readInt();
        this.targetY    = reader.readInt();

        this.threatTick    = reader.readInt();
        this.raidCount     = reader.readInt();
        this.smogFightTick = reader.readInt();
        this.ambushTick    = reader.readInt();

        this.centerX  = reader.readInt();
        this.centerY  = reader.readInt();
        this.strength = reader.readInt();
        this.count    = reader.readInt();

        this.rallyX = reader.readInt();
        this.rallyY = reader.readInt();
    }
}
