package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.engine.map.PreplacedUnit;
import org.fogofwarlabs.sc4j.engine.map.RectangleRegion;
import org.fogofwarlabs.sc4j.engine.map.StartLocation;
import org.fogofwarlabs.sc4j.smogfront.map.MapDecal;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.CustomMapData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Represents a change of an edited map other than its cells: the name, the neutral slot, the start locations, preplaced units, decals,
 * locations, triggers and custom map declarations before and after the change, such as a placed or removed unit, a drawn location, a new
 * player count or an edited trigger.
 */
public final class MapStateEdit implements MapEdit {
    /**
     * Holds the state of a map other than its cells at one time.
     */
    private static final class State {
        private final @NotNull String name;
        private final int neutralSlot;

        private final @NotNull List<@NotNull StartLocation> starts;
        private final @NotNull List<@NotNull PreplacedUnit> units;
        private final @NotNull List<@NotNull MapDecal> decals;
        private final @NotNull List<@NotNull RectangleRegion> locations;

        private final @NotNull List<@NotNull Map<@NotNull String, @Nullable Object>> triggers;
        private final @Nullable CustomMapData customMap;

        private State(@NotNull EditorMap map) {
            this.name        = map.getName();
            this.neutralSlot = map.getNeutralSlot();

            this.starts    = List.copyOf(map.getStartLocations());
            this.units     = List.copyOf(map.getUnits());
            this.decals    = List.copyOf(map.getDecals());
            this.locations = List.copyOf(map.getLocations());

            this.triggers  = List.copyOf(map.getTriggers());
            this.customMap = map.getCustomMap();
        }

        private boolean isSame(@NotNull State other) {
            return this.name.equals(other.name) && this.neutralSlot == other.neutralSlot && this.starts.equals(other.starts) &&
                   this.units.equals(other.units) && this.decals.equals(other.decals) && this.locations.equals(other.locations) &&
                   this.triggers.equals(other.triggers) && this.customMap == other.customMap;
        }

        private void apply(@NotNull EditorMap map) {
            map.setName(this.name);
            map.setNeutralSlot(this.neutralSlot);
            map.setStartLocations(this.starts);
            map.setUnits(this.units);
            map.setDecals(this.decals);
            map.setLocations(this.locations);
            map.setTriggers(this.triggers);
            map.setCustomMap(this.customMap);
        }
    }


    /**
     * Creates a {@link MapStateEdit} instance with the state of a map other than its cells, so that a change of it can be recorded
     * ({@link #finish}).
     *
     * @param map the edited map, before the change
     * @return the created {@link MapStateEdit} instance, without the state after the change until it finishes
     */
    public static @NotNull MapStateEdit start(@NotNull EditorMap map) {
        return new MapStateEdit(map);
    }

    private final @NotNull State before;
    private @NotNull State after;

    private MapStateEdit(@NotNull EditorMap map) {
        this.before = new State(map);
        this.after  = this.before;
    }


    /**
     * Takes the state of a map after the change.
     *
     * @param map the edited map, after the change
     * @return {@code true} if the state changed, {@code false} otherwise
     */
    public boolean finish(@NotNull EditorMap map) {
        this.after = new State(map);

        return !this.after.isSame(this.before);
    }

    /**
     * Takes the change back: the map gets the state from before the change.
     *
     * @param map the edited map, in its state after the change
     */
    @Override
    public void undo(@NotNull EditorMap map) {
        this.before.apply(map);
    }

    /**
     * Makes the change again: the map gets the state from after the change.
     *
     * @param map the edited map, in its state before the change
     */
    @Override
    public void redo(@NotNull EditorMap map) {
        this.after.apply(map);
    }
}
