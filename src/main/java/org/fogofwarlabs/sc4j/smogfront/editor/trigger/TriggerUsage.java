package org.fogofwarlabs.sc4j.smogfront.editor.trigger;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Tells where a map uses a location, a variable, a named unit, a text or a force ({@link TriggerReferences#findUsages}): a field of a condition
 * or an action of a trigger, a counter, a player, a force or the briefing.
 */
public final class TriggerUsage {
    /**
     * Tells what uses the name.
     */
    public enum Place {
        /**
         * A field of a condition of a trigger.
         */
        CONDITION,
        /**
         * A field of an action of a trigger.
         */
        ACTION,
        /**
         * A counter of the map.
         */
        COUNTER,
        /**
         * A player of the map.
         */
        PLAYER,
        /**
         * A force of the map.
         */
        FORCE,
        /**
         * The info of the map.
         */
        INFO,
        /**
         * The briefing of the map.
         */
        BRIEFING
    }

    /**
     * Describes where usages are, each place once: such as {@code trigger 2, trigger 5, counter 1}.
     *
     * @param usages the usages
     * @param texts  the texts of the window
     * @return the description
     */
    public static @NotNull String describe(@NotNull List<@NotNull TriggerUsage> usages, @NotNull TriggerTexts texts) {
        Set<String> places = new LinkedHashSet<>();

        for (TriggerUsage usage : usages) {
            places.add(usage.describe(texts));
        }

        return String.join(", ", new ArrayList<>(places));
    }


    private final @NotNull Place place;
    private final int index;
    private final int partIndex;
    private final @Nullable String field;

    /**
     * Creates a {@link TriggerUsage} instance.
     *
     * @param place     what uses the name
     * @param index     the position of the trigger, counter, player slot or force number; {@code 0} for the info and the briefing
     * @param partIndex the position of the condition or action in its trigger, {@code -1} for another place
     * @param field     the field that holds the name, or {@code null} for none
     */
    public TriggerUsage(@NotNull Place place, int index, int partIndex, @Nullable String field) {
        this.place     = place;
        this.index     = index;
        this.partIndex = partIndex;
        this.field     = field;
    }


    /**
     * @return what uses the name
     */
    public @NotNull Place getPlace() {
        return this.place;
    }

    /**
     * @return the position of the trigger or counter, the slot of the player, or the number of the force
     */
    public int getIndex() {
        return this.index;
    }


    /**
     * @return the field that holds the name, or {@code null} for none
     */
    public @Nullable String findField() {
        return this.field;
    }

    /**
     * Describes the place, numbered from {@code 1}: such as {@code trigger 2}.
     *
     * @param texts the texts of the window
     * @return the description
     */
    public @NotNull String describe(@NotNull TriggerTexts texts) {
        return switch (this.place) {
            case CONDITION, ACTION -> texts.format(TriggerText.USED_IN_TRIGGER, this.index + 1);
            case COUNTER -> texts.format(TriggerText.USED_IN_COUNTER, this.index + 1);
            case PLAYER -> texts.format(TriggerText.USED_IN_PLAYER, this.index + 1);
            case FORCE -> texts.format(TriggerText.USED_IN_FORCE, this.index);
            case INFO -> texts.get(TriggerText.PAGE_SCENARIO);
            case BRIEFING -> texts.get(TriggerText.USED_IN_BRIEFING);
        };
    }

    /**
     * @return the place, the positions and the field, for diagnostics
     */
    @Override
    public @NotNull String toString() {
        return this.place + " " + this.index + (this.partIndex >= 0 ? "." + this.partIndex : "") + (this.field != null ? " " + this.field : "");
    }
}
