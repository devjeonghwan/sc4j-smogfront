package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.fogofwarlabs.sc4j.engine.collision.StandardCollisionSystem;
import org.fogofwarlabs.sc4j.engine.content.definition.UnitProperties;
import org.fogofwarlabs.sc4j.engine.content.type.ContentType;
import org.fogofwarlabs.sc4j.engine.content.type.MovementLayer;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.content.value.CollisionShape;
import org.fogofwarlabs.sc4j.engine.map.RectangleRegion;
import org.fogofwarlabs.sc4j.engine.trigger.TriggerVariable;
import org.fogofwarlabs.sc4j.smogfront.editor.EditorMap;
import org.fogofwarlabs.sc4j.smogfront.editor.MapChecks;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.CustomMapData;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapPlayer;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.MapText;
import org.fogofwarlabs.sc4j.smogfront.trigger.map.TriggerTypeRegistry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Checks a custom map for what keeps it from playing as its triggers mean:
 * <ul>
 * <li>problems: a trigger the game cannot read, such as one that names a location or a named unit the map does not have; units a trigger
 * creates where the ground near the location has no room for them; a player without a start and without units; no trigger that ends the
 * game;</li>
 * <li>notes: no trigger that gives victory; a location or a variable that nothing uses.</li>
 * </ul>
 * Each finding names what it is about, so that it can be shown: a trigger, a place on the map, or the declarations of the map.
 */
public final class CustomMapChecks {
    private static final @NotNull String CREATE_UNITS = "create-units";
    private static final @NotNull String VICTORY = "victory";
    private static final @NotNull List<@NotNull String> ENDS = List.of(VICTORY, "defeat", "draw");

    private static final @NotNull String UNIT_TYPE_FIELD = "unitType";
    private static final @NotNull String LOCATION_FIELD = "location";

    private static final @NotNull String PLACEHOLDER_START = "{";
    private static final float HALF = 0.5f;

    /**
     * One finding of the checks.
     */
    public static final class Finding {
        private final @NotNull String text;
        private final boolean note;
        private final int trigger;
        private final float @Nullable [] place;

        private Finding(@NotNull String text, boolean note, int trigger, float @Nullable [] place) {
            this.text    = text;
            this.note    = note;
            this.trigger = trigger;
            this.place   = place;
        }


        /**
         * @return the shown text
         */
        public @NotNull String getText() {
            return this.text;
        }

        /**
         * @return {@code true} if the finding is a note, {@code false} if it is a problem
         */
        public boolean isNote() {
            return this.note;
        }

        /**
         * @return the index of the trigger the finding is about, {@code -1} for none
         */
        public int getTrigger() {
            return this.trigger;
        }

        /**
         * @return the world x and y of the place the finding is about, or {@code null} for none
         */
        public float @Nullable [] getPlace() {
            return this.place != null ? this.place.clone() : null;
        }
    }


    private final @NotNull TriggerValues values;
    private final @NotNull TriggerTypeRegistry registry;
    private final @NotNull TriggerChecks checks;
    private final @NotNull TriggerReferences references;

    /**
     * Creates a {@link CustomMapChecks} instance.
     *
     * @param values   the names of the values, the checked map and the texts of the findings
     * @param registry the condition and action types
     */
    public CustomMapChecks(@NotNull TriggerValues values, @NotNull TriggerTypeRegistry registry) {
        this.values     = values;
        this.registry   = registry;
        this.checks     = new TriggerChecks(values, registry);
        this.references = new TriggerReferences(registry);
    }


    /**
     * Checks the map.
     *
     * @return the findings, the problems before the notes, empty for a map without findings
     */
    public @NotNull List<@NotNull Finding> check() {
        List<Finding> problems = new ArrayList<>();
        List<Finding> notes = new ArrayList<>();

        this.checkTriggers(problems);
        this.checkRoom(problems);
        this.checkPlayers(problems);
        this.checkEnds(problems, notes);
        this.checkUnused(notes);
        problems.addAll(notes);

        return problems;
    }

    private void checkTriggers(@NotNull List<@NotNull Finding> findings) {
        List<Map<String, Object>> triggers = this.values.getMap().getTriggers();

        for (int index = 0; index < triggers.size(); index++) {
            TriggerProblem problem = this.findProblem(EditorTrigger.of(triggers.get(index)));

            if (problem != null) {
                findings.add(new Finding(this.describe(index, problem.getMessage()), false, index, null));
            }
        }
    }

    private @Nullable TriggerProblem findProblem(@NotNull EditorTrigger trigger) {
        TriggerProblem whole = this.checks.checkTrigger(trigger);

        if (whole != null) {
            return whole;
        }

        for (boolean action : new boolean[]{false, true}) {
            for (TriggerPart part : trigger.getParts(action)) {
                TriggerProblem problem = this.checks.checkPart(action, part);

                if (problem != null) {
                    return problem;
                }
            }
        }

        return null;
    }

    /**
     * Finds the units triggers create where the ground near the location has no room for them, as the game searches a free position.
     */
    private void checkRoom(@NotNull List<@NotNull Finding> findings) {
        EditorMap map = this.values.getMap();
        List<Map<String, Object>> triggers = map.getTriggers();
        List<int[]> places = new ArrayList<>();
        List<Finding> possible = new ArrayList<>();

        for (int index = 0; index < triggers.size(); index++) {
            for (TriggerPart action : EditorTrigger.of(triggers.get(index)).getActions()) {
                RectangleRegion location = action.getType().equals(CREATE_UNITS) ? this.findLocation(action.findValue(LOCATION_FIELD)) : null;
                ContentType type = this.values.findType(UnitType.KIND, action.findValue(UNIT_TYPE_FIELD));
                int extent = type instanceof UnitType unitType ? this.findGroundExtent(unitType) : -1;

                if (location == null || extent < 0) {
                    continue;
                }

                int x = (location.getLeft() + location.getRight()) / 2;
                int y = (location.getTop() + location.getBottom()) / 2;
                String typeName = this.values.getContentName(UnitType.KIND, action.findValue(UNIT_TYPE_FIELD));
                String message = this.values.getTexts().format(TriggerText.CHECK_NO_ROOM, typeName, location.getName());

                places.add(new int[]{x, y, extent});
                possible.add(new Finding(this.describe(index, message), false, index, new float[]{x, y}));
            }
        }

        boolean[] room = MapChecks.findRoom(map, places, StandardCollisionSystem.DEFAULT_SEARCH_DISTANCE);

        for (int index = 0; index < room.length; index++) {
            if (!room[index]) {
                findings.add(possible.get(index));
            }
        }
    }

    /**
     * Returns how far a unit reaches from its centre on the ground, {@code -1} for a unit that flies.
     */
    private int findGroundExtent(@NotNull UnitType type) {
        MovementLayer layer = this.values.getContent().findValue(type, UnitProperties.MOVEMENT_LAYER);
        CollisionShape shape = this.values.getContent().findValue(type, UnitProperties.COLLISION);

        if (layer == MovementLayer.AIR) {
            return -1;
        }

        return shape != null ? Math.max(Math.max(shape.getLeft(), shape.getRight()), Math.max(shape.getUp(), shape.getDown())) : 0;
    }

    private @Nullable RectangleRegion findLocation(@Nullable Object name) {
        for (RectangleRegion location : this.values.getMap().getLocations()) {
            if (location.getName().equals(name)) {
                return location;
            }
        }

        return null;
    }

    private void checkPlayers(@NotNull List<@NotNull Finding> findings) {
        EditorMap map = this.values.getMap();
        CustomMapData customMap = map.getCustomMap();

        if (customMap == null) {
            return;
        }

        for (MapPlayer player : customMap.getPlayers()) {
            int slot = player.getSlotIndex();
            boolean placed = map.getStartLocations().stream().anyMatch(start -> start.getSlotIndex() == slot) ||
                             map.getUnits().stream().anyMatch(unit -> unit.getOwnerSlotIndex() == slot) ||
                             customMap.getNamedUnits().stream().anyMatch(unit -> unit.getSlotIndex() == slot);

            if (!placed) {
                findings.add(new Finding(this.values.getTexts().format(TriggerText.CHECK_PLAYER_EMPTY, this.values.getSlotName(slot)), false, -1,
                                         null));
            }
        }
    }

    private void checkEnds(@NotNull List<@NotNull Finding> problems, @NotNull List<@NotNull Finding> notes) {
        boolean ends = false;
        boolean victory = false;

        for (Map<String, Object> object : this.values.getMap().getTriggers()) {
            for (TriggerPart action : EditorTrigger.of(object).getActions()) {
                ends |= ENDS.contains(action.getType());
                victory |= action.getType().equals(VICTORY);
            }
        }

        if (!ends) {
            problems.add(new Finding(this.values.getTexts().get(TriggerText.CHECK_NO_END), false, -1, null));
        } else if (!victory) {
            notes.add(new Finding(this.values.getTexts().get(TriggerText.CHECK_NO_VICTORY), true, -1, null));
        }
    }

    /**
     * Finds the locations and the variables that nothing uses; a variable a text shows counts as used.
     */
    private void checkUnused(@NotNull List<@NotNull Finding> findings) {
        EditorMap map = this.values.getMap();
        CustomMapData customMap = map.getCustomMap();
        TriggerTexts texts = this.values.getTexts();

        for (RectangleRegion location : map.getLocations()) {
            if (this.references.findUsages(map, TriggerReferences.Target.LOCATION, location.getName()).isEmpty()) {
                float[] place = {(location.getLeft() + location.getRight()) * HALF, (location.getTop() + location.getBottom()) * HALF};

                findings.add(new Finding(texts.format(TriggerText.CHECK_UNUSED_LOCATION, location.getName()), true, -1, place));
            }
        }

        if (customMap == null) {
            return;
        }

        String shown = this.collectShownTexts(customMap);

        for (TriggerVariable variable : customMap.getVariables()) {
            boolean used = !this.references.findUsages(map, TriggerReferences.Target.VARIABLE, variable.getName()).isEmpty() ||
                           shown.contains(PLACEHOLDER_START + variable.getName());

            if (!used) {
                findings.add(new Finding(texts.format(TriggerText.CHECK_UNUSED_VARIABLE, variable.getName()), true, -1, null));
            }
        }
    }

    /**
     * Collects the texts of the map in one string: the declared texts in every language and the texts of the triggers.
     */
    private @NotNull String collectShownTexts(@NotNull CustomMapData customMap) {
        StringBuilder shown = new StringBuilder();

        for (MapText text : customMap.getTexts()) {
            text.getTranslations().values().forEach(translation -> shown.append(translation).append('\n'));
        }

        shown.append(this.values.getMap().getTriggers());

        return shown.toString();
    }

    private @NotNull String describe(int trigger, @NotNull String message) {
        TriggerTexts texts = this.values.getTexts();

        return texts.format(TriggerText.CHECK_TRIGGER, texts.format(TriggerText.TRIGGER_NUMBER, trigger + 1), message);
    }
}
