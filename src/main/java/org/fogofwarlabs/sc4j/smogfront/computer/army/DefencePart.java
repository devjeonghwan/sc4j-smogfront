package org.fogofwarlabs.sc4j.smogfront.computer.army;

import org.fogofwarlabs.sc4j.engine.math.MutablePoint;
import org.fogofwarlabs.sc4j.smogfront.computer.ComputerPart;
import org.fogofwarlabs.sc4j.smogfront.computer.ComputerWorld;
import org.jetbrains.annotations.NotNull;

/**
 * Watches the bases of a computer player: measures the enemy army units the player sees at its structures and notes them as the threat the
 * army meets, the build plan answers with armed structures and an attacking army may come home for; measures those at the structures of its
 * allies as the threat a free army may help against.
 */
public final class DefencePart implements ComputerPart {
    /**
     * The distance from a structure within which an enemy army unit is a threat, in world units.
     */
    private static final int THREAT_REACH = 460;
    /**
     * The number of ticks without threat after which a new threat counts as a further raid.
     */
    private static final int QUIET_TIME = 600;

    private final @NotNull MutablePoint place;
    private final @NotNull MutablePoint allyPlace;

    /**
     * Creates a {@link DefencePart} instance.
     */
    public DefencePart() {
        this.place     = new MutablePoint();
        this.allyPlace = new MutablePoint();
    }

    /**
     * Decides and gives the commands of the part's job.
     * <p>
     * Notes the threat at the structures of the player and at those of its allies; the part gives no command itself.
     *
     * @param world the world of the part's player, refreshed for this decision
     */
    @Override
    public void update(@NotNull ComputerWorld world) {
        int strength = world.getMemory().measureThreat(world.getStructures(), THREAT_REACH, this.place);
        int allyStrength = world.getMemory().measureThreat(world.getAllyStructures(), THREAT_REACH, this.allyPlace);

        world.getArmy().setThreat(this.place.getX(), this.place.getY(), strength, world.getTick(), QUIET_TIME);
        world.getArmy().setAllyThreat(this.allyPlace.getX(), this.allyPlace.getY(), allyStrength);
    }
}
