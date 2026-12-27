package org.fogofwarlabs.sc4j.smogfront.campaign;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Predicate;

/**
 * Tells when a mission of a campaign opens: once a number of the missions it names are done. A mission that another mission chooses with the
 * trigger action {@code set-next-mission} opens as well ({@link CampaignPlay#isOpen}).
 */
public final class MissionUnlock {
    /**
     * Opens from the start.
     */
    public static final @NotNull MissionUnlock START = new MissionUnlock(List.of(), 0);
    /**
     * Opens only when another mission chooses it.
     */
    public static final @NotNull MissionUnlock CHOSEN = new MissionUnlock(List.of(), 1);

    /**
     * Creates the rule of a mission that opens once every one of some missions is done.
     *
     * @param missions the ids of the missions
     * @return the rule
     * @throws IllegalArgumentException if there is no mission
     */
    public static @NotNull MissionUnlock ofAll(@NotNull List<@NotNull String> missions) {
        return create(missions, missions.size());
    }

    /**
     * Creates the rule of a mission that opens once one of some missions is done.
     *
     * @param missions the ids of the missions
     * @return the rule
     * @throws IllegalArgumentException if there is no mission
     */
    public static @NotNull MissionUnlock ofAny(@NotNull List<@NotNull String> missions) {
        return create(missions, 1);
    }

    private static @NotNull MissionUnlock create(@NotNull List<@NotNull String> missions, int needed) {
        if (missions.isEmpty()) {
            throw Exceptions.newIllegalArgumentException("The unlock rule names no mission.");
        }

        return new MissionUnlock(missions, needed);
    }


    private final @NotNull List<@NotNull String> missions;
    private final int needed;

    private MissionUnlock(@NotNull List<@NotNull String> missions, int needed) {
        this.missions = List.copyOf(missions);
        this.needed   = needed;
    }

    /**
     * @return the ids of the missions the rule counts
     */
    public @NotNull List<@NotNull String> getMissions() {
        return this.missions;
    }

    /**
     * @return {@code true} if the mission opens only when another mission chooses it, {@code false} otherwise
     */
    public boolean isChosenOnly() {
        return this.needed > this.missions.size();
    }


    /**
     * Tests whether the mission is open by what is done.
     *
     * @param done tests whether the mission of an id is done
     * @return {@code true} if enough of the missions are done, {@code false} otherwise
     */
    public boolean isOpen(@NotNull Predicate<@NotNull String> done) {
        int count = 0;

        for (String mission : this.missions) {
            if (done.test(mission)) {
                count++;
            }
        }

        return count >= this.needed;
    }
}
