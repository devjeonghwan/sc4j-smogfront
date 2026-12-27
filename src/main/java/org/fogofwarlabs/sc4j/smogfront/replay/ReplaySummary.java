package org.fogofwarlabs.sc4j.smogfront.replay;

import org.fogofwarlabs.sc4j.engine.file.GameFileSummary;
import org.fogofwarlabs.sc4j.engine.game.PlayerSlot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Holds the summary of one replay of the game ({@link SmogfrontReplayFormat#readSummary}): the name of the map, the tick at the end, the
 * slots of the persons and computer players with their factions, the names of the persons and the time the recording began.
 */
public final class ReplaySummary extends GameFileSummary {
    private final @NotNull Map<@NotNull Integer, @NotNull String> names;
    private final long recordedTime;

    /**
     * Creates a {@link ReplaySummary} instance.
     *
     * @param mapName      the name of the game's map as the menus show it
     * @param tick         the tick of the game at the end of the file
     * @param players      the slots of the persons and computer players, copied
     * @param names        the names of the persons by slot index, copied
     * @param recordedTime the time the recording began, in milliseconds since the epoch
     */
    public ReplaySummary(@NotNull String mapName, int tick, @NotNull List<@NotNull PlayerSlot> players,
                         @NotNull Map<@NotNull Integer, @NotNull String> names, long recordedTime) {
        super(mapName, tick, players);

        this.names        = Map.copyOf(names);
        this.recordedTime = recordedTime;
    }

    /**
     * @return the time the recording began, in milliseconds since the epoch
     */
    public long getRecordedTime() {
        return this.recordedTime;
    }


    /**
     * Finds the name of the person of a slot.
     *
     * @param slotIndex the slot index
     * @return the name, or {@code null} if no person played the slot
     */
    public @Nullable String findName(int slotIndex) {
        return this.names.get(slotIndex);
    }
}
